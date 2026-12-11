package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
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
class AppPickerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val clock = installedApp("Clock")
    private val alarm = installedApp("Alarm")
    private val calendar = installedApp("Calendar")
    private val overrides = FakeAppOverridesRepository()
    private val catalog = AppCatalog(FakeInstalledAppsRepository(listOf(clock, alarm, calendar)), overrides)

    @Test
    fun `apps are listed alphabetically and filtered by the search`() = runTest {
        val viewModel = AppPickerViewModel(catalog)
        backgroundScope.launch { viewModel.apps.collect {} }
        advanceUntilIdle()

        assertEquals(listOf("Alarm", "Calendar", "Clock"), viewModel.apps.value.map { it.label })

        viewModel.onQueryChange("cl")
        advanceUntilIdle()
        assertEquals(listOf("Clock"), viewModel.apps.value.map { it.label })
    }

    @Test
    fun `hidden apps are left out and renamed apps show their new label`() = runTest {
        catalog.hide(alarm.id)
        catalog.rename(clock.id, "Time")
        val viewModel = AppPickerViewModel(catalog)
        backgroundScope.launch { viewModel.apps.collect {} }
        advanceUntilIdle()

        assertEquals(listOf("Calendar", "Time"), viewModel.apps.value.map { it.label })
    }
}
