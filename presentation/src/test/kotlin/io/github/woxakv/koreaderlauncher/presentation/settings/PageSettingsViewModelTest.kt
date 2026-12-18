package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.StepGridCellSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.page.StepPageSpacingUseCase
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.page.FakePageLayoutRepository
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
class PageSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val layoutRepository = FakePageLayoutRepository()
    private val launcherSettings = FakeLauncherSettingsRepository()
    private val viewModel by lazy {
        PageSettingsViewModel(
            launcherSettings = launcherSettings,
            layoutRepository = layoutRepository,
            addLauncherWidget = AddLauncherWidgetUseCase(layoutRepository) { "clock" },
            stepGridCellSize = StepGridCellSizeUseCase(launcherSettings), stepPageSpacing = StepPageSpacingUseCase(launcherSettings)
        )
    }

    @Test
    fun `the cell size steps up and down within range`() = runTest {
        backgroundScope.launch { viewModel.cellSizeDp.collect {} }
        advanceUntilIdle()
        assertEquals(GridSettings.DEFAULT_CELL_SIZE_DP, viewModel.cellSizeDp.value)

        viewModel.onCellSizeStep(+1)
        advanceUntilIdle()
        assertEquals(GridSettings.DEFAULT_CELL_SIZE_DP + GridSettings.CELL_SIZE_STEP_DP, viewModel.cellSizeDp.value)

        repeat(20) { viewModel.onCellSizeStep(-1); advanceUntilIdle() }
        assertEquals(GridSettings.MIN_CELL_SIZE_DP, viewModel.cellSizeDp.value)
    }

    @Test
    fun `a Clock can be added to the Page from Settings`() = runTest {
        viewModel.onAddLauncherWidget(LauncherWidget.Clock())
        advanceUntilIdle()

        val clock = layoutRepository.layout.value.pages.first().items.single()
        assertEquals(LauncherWidget.Clock(), clock.widget)
    }

    @Test
    fun `an App List added from Settings goes to the current Page`() = runTest {
        layoutRepository.layout.value = PageLayout(
            pages = listOf(Page(id = "home", name = "Home"), Page(id = "second", name = "Second")),
            currentPageId = "second",
        )

        viewModel.onAddLauncherWidget(LauncherWidget.AppList())
        advanceUntilIdle()

        val pages = layoutRepository.layout.value.pages
        assertEquals(0, pages.first { it.id == "home" }.items.size)
        assertEquals(LauncherWidget.AppList(), pages.first { it.id == "second" }.items.single().widget)
    }

    @Test
    fun `a Clock added from Settings goes to the current Page`() = runTest {
        layoutRepository.layout.value = PageLayout(
            pages = listOf(Page(id = "home", name = "Home"), Page(id = "second", name = "Second")),
            currentPageId = "second",
        )

        viewModel.onAddLauncherWidget(LauncherWidget.Clock())
        advanceUntilIdle()

        val pages = layoutRepository.layout.value.pages
        assertEquals(0, pages.first { it.id == "home" }.items.size)
        assertEquals(1, pages.first { it.id == "second" }.items.size)
    }
}
