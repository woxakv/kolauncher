package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageStep
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val layoutRepository = FakePageLayoutRepository()
    private val launcherSettings = FakeLauncherSettingsRepository()

    private val appActions = FakeAppActions()

    private fun buildViewModel() = testPageViewModel(
        layoutRepository = layoutRepository,
        launcherSettings = launcherSettings,
        appActions = appActions,
    )

    private val grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)

    private fun PageViewModel.items(): List<PageItem> = state.value.page?.items.orEmpty()

    private fun TestScope.measuredViewModel(): PageViewModel = buildViewModel().apply {
        startCollecting(this@measuredViewModel)
        onGridMeasured(columns = grid.columns, rows = grid.rows)
        advanceUntilIdle()
    }

    private fun PageViewModel.startCollecting(scope: TestScope) {
        scope.backgroundScope.launch { state.collect {} }
    }

    @Test
    fun `the Page starts empty`() = runTest {
        val viewModel = measuredViewModel()

        assertEquals(emptyList<PageItem>(), viewModel.items())
        assertEquals(grid, viewModel.state.value.grid)
    }

    @Test
    fun `adding a Clock puts it on the Page at the long-pressed cell`() = runTest {
        val viewModel = measuredViewModel()

        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 5))
        advanceUntilIdle()

        val clock = viewModel.items().single()
        assertEquals(LauncherWidget.Clock(), clock.widget)
        assertEquals(5, clock.row)
    }

    @Test
    fun `moving an item updates the Page and selection follows the item`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id
        viewModel.onSelectItem(id)

        viewModel.onMoveItem(id, col = 0, row = 9)
        advanceUntilIdle()

        assertEquals(9, viewModel.items().single().row)
        assertEquals(id, viewModel.state.value.selectedItemId)
    }

    @Test
    fun `resizing an item updates its spans`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id

        viewModel.onResizeItem(id, spanX = 4, spanY = 3)
        advanceUntilIdle()

        val clock = viewModel.items().single()
        assertEquals(4, clock.spanX)
        assertEquals(3, clock.spanY)
    }

    @Test
    fun `removing the selected item takes it off the Page and ends editing`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id
        viewModel.onSelectItem(id)

        viewModel.onRemoveItem(id)
        advanceUntilIdle()

        assertEquals(emptyList<PageItem>(), viewModel.items())
        assertNull(viewModel.state.value.selectedItemId)
    }

    @Test
    fun `restacking brings an item to the front`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 4))
        advanceUntilIdle()
        val (first, second) = viewModel.items()

        viewModel.onRestackItem(first.id, StackingAction.BRING_TO_FRONT)
        advanceUntilIdle()

        assertEquals(listOf(second.id, first.id), viewModel.items().sortedBy { it.zIndex }.map { it.id })
    }

    @Test
    fun `a Clock's alignment and app are its own settings`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id
        val app = AppId("org.example.clock", "org.example.clock.Main", 0L)

        viewModel.onUpdateWidget<LauncherWidget.Clock>(id) { it.copy(alignment = HorizontalAlignment.CENTER) }
        viewModel.onUpdateWidget<LauncherWidget.Clock>(id) { it.copy(app = app) }
        advanceUntilIdle()

        assertEquals(LauncherWidget.Clock(HorizontalAlignment.CENTER, app), viewModel.items().single().widget)
    }

    @Test
    fun `the layout survives a restart`() = runTest {
        val before = measuredViewModel()
        before.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 3))
        advanceUntilIdle()

        val after = measuredViewModel()

        assertEquals(before.items(), after.items())
    }

    @Test
    fun `a rotation shows the layout fitted to the new grid without rewriting it`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 12))
        advanceUntilIdle()

        viewModel.onGridMeasured(columns = 14, rows = 7)
        advanceUntilIdle()

        assertEquals(5, viewModel.items().single().row)
        assertEquals(12, layoutRepository.layout.value.pages.single().items.single().row)
    }

    @Test
    fun `a new cell size is measured into a new grid that rescales the layout`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 4))
        advanceUntilIdle()

        launcherSettings.setGridCellSizeDp(96)
        advanceUntilIdle()
        assertEquals(96, viewModel.state.value.cellSizeDp)
        viewModel.onGridMeasured(columns = 4, rows = 7)
        advanceUntilIdle()

        val clock = viewModel.items().single()
        assertEquals(2, clock.row)
        assertEquals(1, clock.spanY)
        assertTrue(clock.spanX <= 4)
    }

    @Test
    fun `tapping a Clock opens its chosen app, or reports there is none`() = runTest {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id
        val app = AppId("org.example.clock", "org.example.clock.Main", 0L)

        assertEquals(false, viewModel.onWidgetAppTapped(id))

        viewModel.onUpdateWidget<LauncherWidget.Clock>(id) { it.copy(app = app) }
        advanceUntilIdle()
        assertEquals(true, viewModel.onWidgetAppTapped(id))
        assertEquals(listOf(app), appActions.launched)
    }

    private fun twoPages(current: String? = null) {
        layoutRepository.layout.value = PageLayout(
            pages = listOf(Page(id = "home", name = "Home"), Page(id = "second", name = "Second")),
            currentPageId = current,
        )
    }

    @Test
    fun `shows the stored current Page`() = runTest {
        twoPages(current = "second")

        assertEquals("second", measuredViewModel().state.value.page?.id)
    }

    @Test
    fun `swiping to the next Page shows it and remembers it across restarts`() = runTest {
        twoPages()
        val viewModel = measuredViewModel()

        viewModel.onSwipe(PageStep.NEXT)
        advanceUntilIdle()

        assertEquals("second", viewModel.state.value.page?.id)
        assertEquals("second", measuredViewModel().state.value.page?.id)
    }

    @Test
    fun `swiping past the last Page stays put and reports the edge`() = runTest {
        twoPages(current = "second")
        val viewModel = measuredViewModel()
        val turns = mutableListOf<PageTurn>()

        viewModel.onSwipe(PageStep.NEXT, onEdge = { turns += it })
        advanceUntilIdle()

        assertEquals("second", viewModel.state.value.page?.id)
        assertEquals(listOf<PageTurn>(PageTurn.PastLast), turns)
    }

    @Test
    fun `edits go to the current Page`() = runTest {
        twoPages(current = "second")
        val viewModel = measuredViewModel()

        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()

        val pages = layoutRepository.layout.value.pages
        assertEquals(0, pages.first { it.id == "home" }.items.size)
        assertEquals(1, pages.first { it.id == "second" }.items.size)
    }

    @Test
    fun `a carried item is placed on the Page swiped to, and stays selected there`() = runTest {
        twoPages()
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id

        viewModel.onStartCarry(id)
        viewModel.onSwipe(PageStep.NEXT)
        advanceUntilIdle()
        assertEquals(id, viewModel.state.value.carrying?.itemId)
        viewModel.onPlaceCarried()
        advanceUntilIdle()

        assertEquals("second", viewModel.state.value.page?.id)
        assertEquals(id, viewModel.items().single().id)
        assertEquals(id, viewModel.state.value.selectedItemId)
        assertNull(viewModel.state.value.carrying)
        assertEquals(0, layoutRepository.layout.value.pages.first { it.id == "home" }.items.size)
    }

    @Test
    fun `placing a carried item on a Page without room keeps it carried and says why`() = runTest {
        twoPages()
        layoutRepository.layout.value = layoutRepository.layout.value.let { layout ->
            layout.copy(
                pages = layout.pages.map {
                    if (it.id == "second") it.copy(items = listOf(PageItem("full", 0, 0, 8, 14, 0, LauncherWidget.Clock()))) else it
                },
            )
        }
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()
        val id = viewModel.items().single().id
        val messages = mutableListOf<Int>()
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.collect { messages += it } }

        viewModel.onStartCarry(id)
        viewModel.onSwipe(PageStep.NEXT)
        advanceUntilIdle()
        viewModel.onPlaceCarried()
        advanceUntilIdle()

        assertEquals(listOf(R.string.no_room), messages)
        assertEquals(id, viewModel.state.value.carrying?.itemId)
        assertEquals(1, layoutRepository.layout.value.pages.first { it.id == "home" }.items.size)
    }

    @Test
    fun `cancelling a carry leaves the item where it was`() = runTest {
        twoPages()
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()

        viewModel.onStartCarry(viewModel.items().single().id)
        viewModel.onCancelCarry()
        advanceUntilIdle()

        assertNull(viewModel.state.value.carrying)
        assertEquals(1, viewModel.items().size)
    }

    @Test
    fun `swiping to another Page ends editing`() = runTest {
        twoPages()
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.Clock(), GridPosition(0, 0))
        advanceUntilIdle()

        viewModel.onSwipe(PageStep.NEXT)
        advanceUntilIdle()

        assertNull(viewModel.state.value.selectedItemId)
    }
}
