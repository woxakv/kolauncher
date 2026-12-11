package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.FakeWidgetHost
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.WidgetPlacement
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageViewModelHostedWidgetTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val layoutRepository = FakePageLayoutRepository()
    private val host = FakeWidgetHost()
    private var nextId = 0
    private val grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)
    private val provider = WidgetProvider("com.example.weather", "com.example.weather.Widget", 0)

    private fun TestScope.measuredViewModel() = testPageViewModel(layoutRepository, host = host).apply {
        backgroundScope.launch { state.collect {} }
        onGridMeasured(columns = grid.columns, rows = grid.rows)
        advanceUntilIdle()
    }

    @Test
    fun `a picked widget is placed on the Page at the long-pressed cell, sized to its minimum, and selected`() = runTest {
        val viewModel = measuredViewModel()
        val widget = HostedWidget(host.allocateId(), provider)

        viewModel.onAddHostedWidget(WidgetPlacement(widget, minWidthDp = 250, minHeightDp = 100, at = GridPosition(1, 3)))
        advanceUntilIdle()

        val item = viewModel.state.value.page!!.items.single()
        assertEquals(widget, item.widget)
        assertEquals(listOf(1, 3, 6, 3), listOf(item.col, item.row, item.spanX, item.spanY))
        assertEquals(item.id, viewModel.state.value.selectedItemId)
    }

    @Test
    fun `removing a Hosted widget from the Page frees its widget id`() = runTest {
        val viewModel = measuredViewModel()
        val widget = HostedWidget(host.allocateId(), provider)
        viewModel.onAddHostedWidget(WidgetPlacement(widget, 96, 96, at = null))
        advanceUntilIdle()

        viewModel.onRemoveItem(viewModel.state.value.page!!.items.single().id)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.page!!.items.isEmpty())
        assertEquals(emptySet<Int>(), host.allocatedIds())
    }
}
