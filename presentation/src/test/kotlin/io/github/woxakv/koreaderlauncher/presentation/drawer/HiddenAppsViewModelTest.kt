package io.github.woxakv.koreaderlauncher.presentation.drawer

import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.presentation.FakeAppOverridesRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HiddenAppsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val clock = installedApp("Clock")
    private val maps = installedApp("Maps")
    private val games = installedApp("Games")

    private val overrides = FakeAppOverridesRepository()
    private val catalog = AppCatalog(FakeInstalledAppsRepository(listOf(maps, clock, games)), overrides)

    private suspend fun TestScope.buildViewModel(vararg hidden: String): HiddenAppsViewModel {
        listOf(clock, maps, games).filter { it.label in hidden }.forEach { catalog.hide(it.id) }
        val viewModel = HiddenAppsViewModel(catalog)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun HiddenAppsViewModel.labels() = state.value.apps.map { it.label }

    @Test
    fun `lists only hidden apps, alphabetically`() = runTest(testDispatcher) {
        assertEquals(listOf("Games", "Maps"), buildViewModel("Maps", "Games").labels())
    }

    @Test
    fun `hidden apps show their renamed labels`() = runTest(testDispatcher) {
        catalog.rename(maps.id, "Atlas")

        assertEquals(listOf("Atlas"), buildViewModel("Maps").labels())
    }

    @Test
    fun `unhiding an app takes it off the hidden list and back into the drawer`() = runTest(testDispatcher) {
        val viewModel = buildViewModel("Maps", "Games")

        viewModel.onUnhide(viewModel.state.value.apps.first { it.label == "Maps" })
        advanceUntilIdle()

        assertEquals(listOf("Games"), viewModel.labels())
        assertEquals(listOf("Maps", "Clock"), catalog.visibleApps().first().map { it.label })
    }

    @Test
    fun `the hidden list can be searched`() = runTest(testDispatcher) {
        val viewModel = buildViewModel("Maps", "Games")

        viewModel.onQueryChange("gam")
        advanceUntilIdle()

        assertEquals(listOf("Games"), viewModel.labels())
    }
}
