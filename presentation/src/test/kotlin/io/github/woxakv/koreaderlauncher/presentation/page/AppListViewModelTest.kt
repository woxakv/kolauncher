package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.page.AppListEntry
import io.github.woxakv.koreaderlauncher.domain.page.AppSlot
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeAppOverridesRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val reader = installedApp("Reader")
    private val notes = installedApp("Notes")
    private val gone = installedApp("Gone")
    private val installedApps = FakeInstalledAppsRepository(listOf(reader, notes, gone))
    private val catalog = AppCatalog(installedApps, FakeAppOverridesRepository())
    private val appActions = FakeAppActions()

    private val list = LauncherWidget.AppList(
        slots = listOf(AppSlot(reader.id), AppSlot(notes.id, customLabel = "Jot"), AppSlot(gone.id), AppSlot()),
    )

    @Test
    fun `entries follow drawer renames, keep hidden apps and mark uninstalled ones unavailable`() = runTest {
        val viewModel = AppListViewModel(catalog, appActions)
        backgroundScope.launch { viewModel.installed.collect {} }
        catalog.rename(reader.id, "Books")
        catalog.hide(notes.id)
        installedApps.apps.value = listOf(reader, notes)
        advanceUntilIdle()

        assertEquals(
            listOf(
                AppListEntry.App(reader.id, "Books"),
                AppListEntry.App(notes.id, "Jot"),
                AppListEntry.Unavailable(gone.id, gone.id.packageName),
                AppListEntry.Empty,
            ),
            viewModel.entries(list),
        )
    }

    @Test
    fun `tapping an installed entry launches its app`() = runTest {
        val viewModel = AppListViewModel(catalog, appActions)

        viewModel.onEntryTapped(AppListEntry.App(reader.id, "Reader"))

        assertEquals(listOf(reader.id), appActions.launched)
    }
}
