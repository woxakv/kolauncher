package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.ScreenNames
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One row of the gesture target picker. [key] is a String, so it can key a lazy list. */
data class GestureTargetOption(val target: GestureTarget, val label: String) {
    val key: String
        get() = when (target) {
            is GestureTarget.App -> "app:${target.app.packageName}/${target.app.activityName}/${target.app.userSerial}"
            is GestureTarget.Shortcut -> target.shortcut.identity
            is GestureTarget.Screen -> "screen:${target.screen.name}"
        }
}

/** Picks what a swipe opens: any app the drawer lists, a pinned shortcut, or one of the launcher's own screens. */
@HiltViewModel
class GestureTargetPickerViewModel @Inject constructor(
    catalog: AppCatalog,
    shortcuts: PinnedShortcutsRepository,
    private val storageAccess: StorageAccessRepository,
    private val names: ScreenNames,
) : ViewModel() {

    /** The launcher's own screens that have data behind them: Library needs the Books folder, Stats and Vocabulary the KOReader folder. */
    private val screens = MutableStateFlow<List<GestureTargetOption>>(emptyList())

    init {
        viewModelScope.launch {
            val books = storageAccess.hasAccess(StorageTarget.BOOKS)
            val koreader = storageAccess.hasAccess(StorageTarget.KOREADER)
            screens.value = listOfNotNull(
                NavTab.LIBRARY.takeIf { books },
                NavTab.STATS.takeIf { koreader },
                NavTab.VOCABULARY.takeIf { koreader },
                NavTab.SETTINGS,
            ).map { GestureTargetOption(GestureTarget.Screen(it), names.openScreen(it)) }
        }
    }


    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val options: StateFlow<List<GestureTargetOption>> = combine(
        catalog.visibleApps(),
        shortcuts.pinnedShortcuts(),
        screens,
        _query,
    ) { apps, pinned, screenOptions, query ->
        val all = apps.map { GestureTargetOption(GestureTarget.App(it.id), it.label) } +
            pinned.map { GestureTargetOption(GestureTarget.Shortcut(it.id), it.label) } + screenOptions
        searchByLabel(all, query) { it.label }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(query: String) {
        _query.value = query
    }
}
