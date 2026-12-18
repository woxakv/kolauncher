package io.github.woxakv.koreaderlauncher.presentation.drawer

import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.presentation.language.FakeScreenNames
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeAppOverridesRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakePinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeStorageAccessRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeUserProfilesRepository
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import io.github.woxakv.koreaderlauncher.presentation.pinnedShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppDrawerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun app(label: String) = installedApp(label)

    private val clock = app("Clock")
    private val koreader = app("KOReader")
    private val maps = app("Maps")

    private val repository = FakeInstalledAppsRepository(listOf(maps, koreader, clock))
    private val overrides = FakeAppOverridesRepository()
    private val profiles = FakeUserProfilesRepository()
    private val actions = FakeAppActions()
    private val settings = FakeLauncherSettingsRepository()
    private val shortcuts = FakePinnedShortcutsRepository()
    private var koreaderGranted = true
    private var booksGranted = true

    private fun TestScope.buildViewModel(): AppDrawerViewModel {
        val storage = FakeStorageAccessRepository(
            *listOfNotNull(StorageTarget.KOREADER.takeIf { koreaderGranted }, StorageTarget.BOOKS.takeIf { booksGranted }).toTypedArray(),
        )
        val viewModel = AppDrawerViewModel(
            AppCatalog(repository, overrides),
            profiles,
            actions,
            settings,
            shortcuts,
            storage,
            names = FakeScreenNames,
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun AppDrawerViewModel.labels() = state.value.entries.map { it.label }

    @Test
    fun `lists every installed app with an entry for each tab, alphabetically`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        assertEquals(
            listOf("Clock", "KOReader", "Library", "Maps", "Reading stats", "Settings", "Vocabulary"),
            viewModel.labels(),
        )
    }

    @Test
    fun `the tabs are listed whatever the KOReader folder, and Library only once the Books folder is chosen`() = runTest(testDispatcher) {
        koreaderGranted = false
        booksGranted = false
        val viewModel = buildViewModel()

        assertEquals(
            listOf("Clock", "KOReader", "Maps", "Reading stats", "Settings", "Vocabulary"),
            viewModel.labels(),
        )
    }

    @Test
    fun `the state carries the drawer's Arrangement and follows its changes`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        assertEquals(Arrangement(), viewModel.state.value.arrangement)

        val grid = Arrangement(kind = ArrangementKind.GRID, columns = 3)
        settings.drawerArrangement.value = grid
        advanceUntilIdle()

        assertEquals(grid, viewModel.state.value.arrangement)
    }

    @Test
    fun `the list follows apps being installed and removed`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        repository.apps.value = listOf(maps, app("Anki"))
        advanceUntilIdle()

        assertEquals(listOf("Anki", "Library", "Maps", "Reading stats", "Settings", "Vocabulary"), viewModel.labels())
    }

    @Test
    fun `typing a query keeps only matching apps and entries`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onQueryChange("o")
        advanceUntilIdle()

        assertEquals("o", viewModel.state.value.query)
        assertEquals(listOf("Clock", "KOReader", "Vocabulary"), viewModel.labels())
    }

    @Test
    fun `search finds the Stats and Vocabulary entries`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onQueryChange("stats")
        advanceUntilIdle()
        assertEquals(listOf("Reading stats"), viewModel.labels())

        viewModel.onQueryChange("vocab")
        advanceUntilIdle()
        assertEquals(listOf("Vocabulary"), viewModel.labels())
    }

    @Test
    fun `clearing the query lists everything again`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        viewModel.onQueryChange("maps")
        advanceUntilIdle()

        viewModel.onQueryChange("")
        advanceUntilIdle()

        assertEquals(7, viewModel.labels().size)
    }

    private fun TestScope.collectEvents(viewModel: AppDrawerViewModel): List<AppDrawerEvent> {
        val events = mutableListOf<AppDrawerEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events.add(it) } }
        return events
    }

    @Test
    fun `tapping an app launches it and closes the drawer`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        val events = collectEvents(viewModel)

        viewModel.onEntrySelected(DrawerEntry.App(koreader))
        advanceUntilIdle()

        assertEquals(listOf(koreader.id), actions.launched)
        assertEquals(listOf(AppDrawerEvent.Close), events)
    }

    @Test
    fun `tapping the Stats or Vocabulary entry opens its screen`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        val events = collectEvents(viewModel)

        viewModel.onEntrySelected(DrawerEntry.Screen(DrawerScreen.STATS))
        viewModel.onEntrySelected(DrawerEntry.Screen(DrawerScreen.VOCABULARY))
        advanceUntilIdle()

        assertEquals(
            listOf(AppDrawerEvent.OpenScreen(DrawerScreen.STATS), AppDrawerEvent.OpenScreen(DrawerScreen.VOCABULARY)),
            events,
        )
        assertEquals(emptyList<AppId>(), actions.launched)
    }

    @Test
    fun `submitting the search opens the first result`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        viewModel.onQueryChange("ma")
        advanceUntilIdle()

        viewModel.onSearchSubmitted()
        advanceUntilIdle()

        assertEquals(listOf(maps.id), actions.launched)
    }

    @Test
    fun `submitting a search with no results does nothing`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        val events = collectEvents(viewModel)
        viewModel.onQueryChange("xyz")
        advanceUntilIdle()

        viewModel.onSearchSubmitted()
        advanceUntilIdle()

        assertEquals(emptyList<AppId>(), actions.launched)
        assertEquals(emptyList<AppDrawerEvent>(), events)
    }

    @Test
    fun `long-press actions open App info or ask to uninstall`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onAppInfo(clock)
        viewModel.onUninstall(maps)

        assertEquals(listOf(clock.id), actions.infoOpened)
        assertEquals(listOf(maps.id), actions.uninstalled)
    }

    @Test
    fun `the keyboard opens automatically when the setting is on`() = runTest(testDispatcher) {
        assertTrue(buildViewModel().state.value.autoOpenKeyboard)
    }

    @Test
    fun `the keyboard stays closed when the setting is off`() = runTest(testDispatcher) {
        settings.autoOpenKeyboard.value = false

        assertFalse(buildViewModel().state.value.autoOpenKeyboard)
    }

    @Test
    fun `without KOReader access the drawer still lists the tabs`() = runTest(testDispatcher) {
        koreaderGranted = false

        assertEquals(listOf("Clock", "KOReader", "Library", "Maps", "Reading stats", "Settings", "Vocabulary"), buildViewModel().labels())
    }

    // Open the app when search leaves only one

    @Test
    fun `typing down to one app opens it when the setting is on`() = runTest(testDispatcher) {
        settings.openSingleSearchMatch.value = true
        val viewModel = buildViewModel()
        val events = collectEvents(viewModel)

        viewModel.onQueryChange("ma")
        advanceUntilIdle()

        assertEquals(listOf(maps.id), actions.launched)
        assertEquals(listOf(AppDrawerEvent.Close), events)
    }

    @Test
    fun `typing down to one app opens nothing when the setting is off`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onQueryChange("ma")
        advanceUntilIdle()

        assertEquals(emptyList<AppId>(), actions.launched)
    }

    @Test
    fun `deleting text back to one app does not open it`() = runTest(testDispatcher) {
        settings.openSingleSearchMatch.value = true
        val viewModel = buildViewModel()

        viewModel.onQueryChange("mapz")
        advanceUntilIdle()
        viewModel.onQueryChange("map")
        advanceUntilIdle()

        assertEquals(listOf("Maps"), viewModel.labels())
        assertEquals(emptyList<AppId>(), actions.launched)
    }

    @Test
    fun `several matches open nothing`() = runTest(testDispatcher) {
        settings.openSingleSearchMatch.value = true
        val viewModel = buildViewModel()

        viewModel.onQueryChange("o")
        advanceUntilIdle()

        assertEquals(emptyList<AppId>(), actions.launched)
    }

    @Test
    fun `the list follows the vertical alignment setting`() = runTest(testDispatcher) {
        assertEquals(VerticalAlignment.TOP, buildViewModel().state.value.verticalAlignment)
        settings.drawerVerticalAlignment.value = VerticalAlignment.BOTTOM
        advanceUntilIdle()

        assertEquals(VerticalAlignment.BOTTOM, buildViewModel().state.value.verticalAlignment)
    }

    // Hidden and renamed apps (#10)

    @Test
    fun `hiding an app removes it from the drawer`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onHide(maps)
        advanceUntilIdle()

        assertEquals(listOf("Clock", "KOReader", "Library", "Reading stats", "Settings", "Vocabulary"), viewModel.labels())
    }

    @Test
    fun `a renamed app shows and sorts under its new label`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()

        viewModel.onRename(maps, "Atlas")
        advanceUntilIdle()

        assertEquals(listOf("Atlas", "Clock", "KOReader", "Library", "Reading stats", "Settings", "Vocabulary"), viewModel.labels())
    }

    @Test
    fun `search matches the renamed label`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        viewModel.onRename(koreader, "Books")
        viewModel.onQueryChange("book")
        advanceUntilIdle()

        assertEquals(listOf("Books"), viewModel.labels())
    }

    @Test
    fun `a blank rename restores the app's own label`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        viewModel.onRename(maps, "Atlas")
        advanceUntilIdle()

        viewModel.onRename(maps, " ")
        advanceUntilIdle()

        assertEquals(listOf("Clock", "KOReader", "Library", "Maps", "Reading stats", "Settings", "Vocabulary"), viewModel.labels())
    }

    // Profile sections (#10)

    private val personal = UserProfile(serial = 0, type = ProfileType.PERSONAL, isPaused = false)
    private val work = UserProfile(serial = 10, type = ProfileType.WORK, isPaused = false)
    private val privateSpace = UserProfile(serial = 11, type = ProfileType.PRIVATE, isPaused = false)
    private val workMail = installedApp("Work mail", ProfileType.WORK, userSerial = 10)
    private val bank = installedApp("Bank", ProfileType.PRIVATE, userSerial = 11)

    private fun AppDrawerViewModel.sections() =
        state.value.sections.map { section -> section.type to section.entries.map { it.label } }

    @Test
    fun `with only a personal profile the drawer has a single section`() = runTest(testDispatcher) {
        assertEquals(
            listOf(ProfileType.PERSONAL to listOf("Clock", "KOReader", "Library", "Maps", "Reading stats", "Settings", "Vocabulary")),
            buildViewModel().sections(),
        )
    }

    @Test
    fun `each tab lists only its own profile's apps`() = runTest(testDispatcher) {
        repository.apps.value = listOf(bank, workMail, maps)
        profiles.profiles.value = listOf(personal, work, privateSpace)
        val viewModel = buildViewModel()

        assertEquals(listOf(ProfileType.PERSONAL to listOf("Library", "Maps", "Reading stats", "Settings", "Vocabulary")), viewModel.sections())

        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()
        assertEquals(listOf(ProfileType.WORK to listOf("Work mail")), viewModel.sections())

        viewModel.onTabSelected(ProfileType.PRIVATE)
        advanceUntilIdle()
        assertEquals(listOf(ProfileType.PRIVATE to listOf("Bank")), viewModel.sections())
    }

    @Test
    fun `a work app launches in its own profile`() = runTest(testDispatcher) {
        repository.apps.value = listOf(workMail)
        profiles.profiles.value = listOf(personal, work)
        val viewModel = buildViewModel()
        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()

        viewModel.onEntrySelected(viewModel.state.value.sections.single { it.type == ProfileType.WORK }.entries.single())

        assertEquals(listOf(workMail.id), actions.launched)
        assertEquals(10L, actions.launched.single().userSerial)
    }

    @Test
    fun `a locked Private Space keeps its tab but hides its apps`() = runTest(testDispatcher) {
        repository.apps.value = listOf(maps, bank)
        profiles.profiles.value = listOf(personal, privateSpace.copy(isPaused = true))
        val viewModel = buildViewModel()

        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.PRIVATE), viewModel.state.value.tabs)
        viewModel.onTabSelected(ProfileType.PRIVATE)
        advanceUntilIdle()

        assertEquals(listOf(ProfileType.PRIVATE to emptyList<String>()), viewModel.sections())
    }

    @Test
    fun `a query searches every profile at once, whatever tab is open`() = runTest(testDispatcher) {
        val workMaps = installedApp("Work maps", ProfileType.WORK, userSerial = 10)
        repository.apps.value = listOf(maps, workMaps, workMail, bank)
        profiles.profiles.value = listOf(personal, work, privateSpace)
        val viewModel = buildViewModel()

        viewModel.onQueryChange("ma")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.searchesAllProfiles)
        assertEquals(listOf("Maps", "Work mail", "Work maps"), viewModel.labels())
        assertEquals(1, viewModel.state.value.sections.size)

        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()
        assertEquals(listOf("Maps", "Work mail", "Work maps"), viewModel.labels())
    }

    @Test
    fun `clearing the query returns to the open tab`() = runTest(testDispatcher) {
        repository.apps.value = listOf(maps, workMail)
        profiles.profiles.value = listOf(personal, work)
        val viewModel = buildViewModel()
        viewModel.onQueryChange("mail")
        advanceUntilIdle()
        assertEquals(listOf("Work mail"), viewModel.labels())

        viewModel.onQueryChange("")
        advanceUntilIdle()

        assertFalse(viewModel.state.value.searchesAllProfiles)
        assertEquals(listOf(ProfileType.PERSONAL to listOf("Library", "Maps", "Reading stats", "Settings", "Vocabulary")), viewModel.sections())
    }

    @Test
    fun `search does not list apps of a locked Private Space`() = runTest(testDispatcher) {
        repository.apps.value = listOf(maps, bank)
        profiles.profiles.value = listOf(personal, privateSpace.copy(isPaused = true))
        val viewModel = buildViewModel()

        viewModel.onQueryChange("bank")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), viewModel.labels())
    }

    @Test
    fun `with a single profile search keeps no all-profile mode`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        viewModel.onQueryChange("map")
        advanceUntilIdle()

        assertFalse(viewModel.state.value.searchesAllProfiles)
        assertEquals(listOf("Maps"), viewModel.labels())
    }

    @Test
    fun `tabs show only the profiles that exist, in order`() = runTest(testDispatcher) {
        profiles.profiles.value = listOf(privateSpace, work, personal)
        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.WORK, ProfileType.PRIVATE), buildViewModel().state.value.tabs)
    }

    @Test
    fun `a single profile has no tabs and shows everything`() = runTest(testDispatcher) {
        repository.apps.value = listOf(maps, workMail)
        val viewModel = buildViewModel()

        assertEquals(emptyList<ProfileType>(), viewModel.state.value.tabs)
        assertEquals(listOf("Library", "Maps", "Reading stats", "Settings", "Vocabulary", "Work mail"), viewModel.labels().sortedBy { it.first() })
    }

    @Test
    fun `the drawer opens on Personal`() = runTest(testDispatcher) {
        profiles.profiles.value = listOf(personal, work)
        assertEquals(ProfileType.PERSONAL, buildViewModel().state.value.selectedTab)
    }

    @Test
    fun `the drawer falls back to Personal when the open profile goes away`() = runTest(testDispatcher) {
        profiles.profiles.value = listOf(personal, work)
        val viewModel = buildViewModel()
        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()
        assertEquals(ProfileType.WORK, viewModel.state.value.selectedTab)

        profiles.profiles.value = listOf(personal)
        advanceUntilIdle()

        assertEquals(ProfileType.PERSONAL, viewModel.state.value.selectedTab)
        assertEquals(emptyList<ProfileType>(), viewModel.state.value.tabs)
    }

    @Test
    fun `a profile that comes back does not bring its tab back`() = runTest(testDispatcher) {
        profiles.profiles.value = listOf(personal, work)
        val viewModel = buildViewModel()
        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()
        profiles.profiles.value = listOf(personal)
        advanceUntilIdle()

        profiles.profiles.value = listOf(personal, work)
        advanceUntilIdle()

        assertEquals(ProfileType.PERSONAL, viewModel.state.value.selectedTab)
    }

    @Test
    fun `tabs follow a profile being added`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        profiles.profiles.value = listOf(personal, work)
        advanceUntilIdle()

        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.WORK), viewModel.state.value.tabs)
    }

    @Test
    fun `submitting the search opens the first result across profiles`() = runTest(testDispatcher) {
        repository.apps.value = listOf(workMail)
        profiles.profiles.value = listOf(personal, work)
        val viewModel = buildViewModel()
        viewModel.onTabSelected(ProfileType.WORK)
        viewModel.onQueryChange("mail")
        advanceUntilIdle()

        viewModel.onSearchSubmitted()
        advanceUntilIdle()

        assertEquals(listOf(workMail.id), actions.launched)
    }

    @Test
    fun `the Private Space and work sections can be locked, unlocked, paused and resumed`() = runTest(testDispatcher) {
        val locked = privateSpace.copy(isPaused = true)
        profiles.profiles.value = listOf(personal, work, locked)
        val viewModel = buildViewModel()

        viewModel.onTogglePaused(locked)
        viewModel.onTogglePaused(work)

        assertEquals(listOf(locked to false, work to true), profiles.pauseRequests)
    }

    @Test
    fun `pinned shortcuts are listed with the apps and launch when chosen`() = runTest(testDispatcher) {
        val article = pinnedShortcut("Article")
        shortcuts.shortcuts.value = listOf(article)
        val viewModel = buildViewModel()

        assertEquals(
            listOf("Article", "Clock", "KOReader", "Library", "Maps", "Reading stats", "Settings", "Vocabulary"),
            viewModel.labels(),
        )

        viewModel.onEntrySelected(viewModel.state.value.entries.first())
        advanceUntilIdle()
        assertEquals(listOf(article.id), shortcuts.launched)
    }

    @Test
    fun `a pinned shortcut can be removed from the drawer`() = runTest(testDispatcher) {
        val article = pinnedShortcut("Article")
        shortcuts.shortcuts.value = listOf(article)
        val viewModel = buildViewModel()

        viewModel.onUnpin(article)
        advanceUntilIdle()

        assertEquals(listOf(article.id), shortcuts.unpinned)
        assertFalse("Article" in viewModel.labels())
    }
}
