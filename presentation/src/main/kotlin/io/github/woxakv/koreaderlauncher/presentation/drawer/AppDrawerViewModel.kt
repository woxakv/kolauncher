package io.github.woxakv.koreaderlauncher.presentation.drawer

import io.github.woxakv.koreaderlauncher.presentation.language.ScreenNames
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel
import io.github.woxakv.koreaderlauncher.domain.apps.sectionByProfile
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppDrawerViewModel @Inject constructor(
    private val catalog: AppCatalog,
    private val userProfiles: UserProfilesRepository,
    private val appActions: AppActions,
    private val launcherSettings: LauncherSettingsRepository,
    private val shortcuts: PinnedShortcutsRepository,
    private val storageAccess: StorageAccessRepository,
    private val names: ScreenNames,
) : ViewModel() {

    private val _query = MutableStateFlow("")

    /**
     * The search text, updated synchronously so a TextField can bind to it
     * directly ([state] lags it by a dispatch).
     */
    val query: StateFlow<String> = _query.asStateFlow()

    private val requestedTab = MutableStateFlow(ProfileType.PERSONAL)

    /** Whether the Books folder is chosen: the Library tab is listed only then (false until read). */
    private val booksAccess = MutableStateFlow(false)

    private val drawerContent = combine(
        catalog.visibleApps(),
        userProfiles.profiles(),
        _query,
        launcherSettings.autoOpenKeyboard,
        shortcuts.pinnedShortcuts(),
    ) { apps, profiles, query, autoOpenKeyboard, pinned ->
        DrawerInputs(apps, profiles, query, autoOpenKeyboard, pinned)
    }

    private val drawerState = combine(drawerContent, requestedTab, booksAccess) { inputs, requested, hasBooks ->
        val (apps, profiles, query, autoOpenKeyboard, pinned) = inputs
        // Tabs appear only when more than one profile exists; the open one
        // falls back to Personal if its profile went away.
        val tabs = ProfileType.entries
            .filter { type -> type == ProfileType.PERSONAL || profiles.any { it.type == type } }
            .takeIf { it.size > 1 }
            .orEmpty()
        val selected = requested.takeIf { it in tabs } ?: ProfileType.PERSONAL
        // A request whose profile went away is forgotten, so it does not return with the profile.
        if (selected != requested) requestedTab.value = selected

        val entries = apps.map(DrawerEntry::App) +
            pinned.map(DrawerEntry::Shortcut) +
            // Every tab is an entry of its own; the Library has books to show only once their folder is chosen.
            DrawerScreen.entries
                .filter { it != DrawerScreen.LIBRARY || hasBooks }
                .map { DrawerEntry.Screen(it, names.drawerScreen(it)) }
        // A query looks in every profile at once; the tabs only browse the empty search.
        val searchesAllProfiles = tabs.isNotEmpty() && query.isNotBlank()
        val privateLocked = profiles.any { it.type == ProfileType.PRIVATE && it.isPaused }
        val inScope = when {
            tabs.isEmpty() -> entries
            searchesAllProfiles -> entries.filterNot { it.profile == ProfileType.PRIVATE && privateLocked }
            else -> entries.filter { it.profile == selected }
        }
        val matching = searchByLabel(inScope, query) { it.label }
        val sections = if (searchesAllProfiles) {
            // One flat list: each row carries a profile badge instead of a heading.
            listOfNotNull(matching.takeIf { it.isNotEmpty() }?.let { DrawerSection(ProfileType.PERSONAL, null, it) })
        } else {
            sectionByProfile(matching, profiles, keepEmpty = query.isBlank()) { it.profile }
                .filter { tabs.isEmpty() || it.type == selected }
                .map { DrawerSection(it.type, it.profile, it.items) }
        }
        AppDrawerUiState(
            query = query,
            tabs = tabs,
            selectedTab = selected,
            sections = sections,
            searchesAllProfiles = searchesAllProfiles,
            autoOpenKeyboard = autoOpenKeyboard,
        )
    }

    val state: StateFlow<AppDrawerUiState> = combine(
        drawerState,
        launcherSettings.drawerArrangement,
        launcherSettings.drawerVerticalAlignment,
    ) { state, arrangement, alignment ->
        state.copy(arrangement = arrangement, verticalAlignment = alignment)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDrawerUiState())

    private val _events = Channel<AppDrawerEvent>(Channel.BUFFERED)

    /** One-off navigation requests for the screen hosting the drawer. */
    val events: Flow<AppDrawerEvent> = _events.receiveAsFlow()

    /** True after the search grew (the user typed on): only then can a single match open. */
    private var typedForward = false

    init {
        viewModelScope.launch { booksAccess.value = storageAccess.hasAccess(StorageTarget.BOOKS) }
        viewModelScope.launch {
            // One collector, so a launch can't come twice for the same text.
            state.collect { current ->
                if (!typedForward || current.query != _query.value) return@collect
                typedForward = false
                val only = current.entries.singleOrNull() ?: return@collect
                if (launcherSettings.openSingleSearchMatch.first()) onEntrySelected(only)
            }
        }
    }

    fun onQueryChange(query: String) {
        // Deleting text never opens an app, so fixing a typo can't launch the wrong one.
        typedForward = query.isNotBlank() && query.length > _query.value.length
        _query.value = query
    }

    /** Opens a drawer tab; the search text carries over. */
    fun onTabSelected(tab: ProfileType) {
        typedForward = false
        requestedTab.value = tab
    }

    fun onEntrySelected(entry: DrawerEntry) {
        val event = when (entry) {
            is DrawerEntry.App -> {
                appActions.launch(entry.app.id)
                AppDrawerEvent.Close
            }
            is DrawerEntry.Shortcut -> {
                shortcuts.launch(entry.shortcut.id)
                AppDrawerEvent.Close
            }
            is DrawerEntry.Screen -> AppDrawerEvent.OpenScreen(entry.screen)
        }
        viewModelScope.launch { _events.send(event) }
    }

    /** The keyboard's Go/Enter key: opens the first result. */
    fun onSearchSubmitted() {
        state.value.entries.firstOrNull()?.let(::onEntrySelected)
    }

    fun onAppInfo(app: InstalledApp) = appActions.openAppInfo(app.id)

    fun onUninstall(app: InstalledApp) = appActions.uninstall(app.id)

    fun onHide(app: InstalledApp) {
        viewModelScope.launch { catalog.hide(app.id) }
    }

    /** A blank [label] restores the app's own label. */
    fun onRename(app: InstalledApp, label: String) {
        viewModelScope.launch { catalog.rename(app.id, label) }
    }

    /** Removes a pinned shortcut from the launcher (the app that published it keeps it). */
    fun onUnpin(shortcut: PinnedShortcut) = shortcuts.unpin(shortcut.id)

    /** Pauses or resumes a work profile; locks or unlocks Private Space. */
    fun onTogglePaused(profile: UserProfile) = userProfiles.setPaused(profile, paused = !profile.isPaused)
}

private data class DrawerInputs(
    val apps: List<InstalledApp>,
    val profiles: List<UserProfile>,
    val query: String,
    val autoOpenKeyboard: Boolean,
    val pinned: List<PinnedShortcut>,
)
