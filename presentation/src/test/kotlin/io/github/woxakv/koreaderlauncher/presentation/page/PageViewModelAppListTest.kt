package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.page.AppSlot
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.ListDirection
import io.github.woxakv.koreaderlauncher.domain.page.resizeAppSlots
import io.github.woxakv.koreaderlauncher.domain.page.withApp
import io.github.woxakv.koreaderlauncher.domain.page.withCustomLabel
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
import org.junit.Before
import org.junit.Test

/** Adding and configuring App Lists from the Page. */
@OptIn(ExperimentalCoroutinesApi::class)
class PageViewModelAppListTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val layoutRepository = FakePageLayoutRepository()

    private val reader = AppId("org.example.reader", "org.example.reader.Main", 0L)
    private val notes = AppId("org.example.notes", "org.example.notes.Main", 0L)

    private fun TestScope.measuredViewModel(): PageViewModel = testPageViewModel(layoutRepository).apply {
        backgroundScope.launch { state.collect {} }
        onGridMeasured(columns = 6, rows = 10)
        advanceUntilIdle()
    }

    private fun PageViewModel.appList(id: String) =
        state.value.page!!.items.single { it.id == id }.widget as LauncherWidget.AppList

    private fun TestScope.viewModelWithAppList(): Pair<PageViewModel, String> {
        val viewModel = measuredViewModel()
        viewModel.onAddLauncherWidget(LauncherWidget.AppList(), GridPosition(0, 1))
        advanceUntilIdle()
        return viewModel to viewModel.state.value.page!!.items.single().id
    }

    @Test
    fun `adding an App List puts an empty list at the long-pressed cell and selects it`() = runTest {
        val (viewModel, id) = viewModelWithAppList()

        val item = viewModel.state.value.page!!.items.single()
        assertEquals(LauncherWidget.AppList(), item.widget)
        assertEquals(1, item.row)
        assertEquals(id, viewModel.state.value.selectedItemId)
    }

    @Test
    fun `slot count, direction and alignment can be changed`() = runTest {
        val (viewModel, id) = viewModelWithAppList()

        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.resizeAppSlots(2) }
        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.copy(direction = ListDirection.HORIZONTAL) }
        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.copy(alignment = HorizontalAlignment.END) }
        advanceUntilIdle()

        val list = viewModel.appList(id)
        assertEquals(2, list.slots.size)
        assertEquals(ListDirection.HORIZONTAL, list.direction)
        assertEquals(HorizontalAlignment.END, list.alignment)
        assertEquals(2, viewModel.state.value.page!!.items.single().spanX)
    }

    @Test
    fun `apps are picked into slots and entries can be renamed or emptied`() = runTest {
        val (viewModel, id) = viewModelWithAppList()

        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.withApp(0, reader) }
        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.withApp(3, notes) }
        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.withCustomLabel(0, "Books") }
        advanceUntilIdle()
        assertEquals(
            listOf(AppSlot(reader, "Books"), AppSlot(), AppSlot(), AppSlot(notes)),
            viewModel.appList(id).slots,
        )

        viewModel.onUpdateWidget<LauncherWidget.AppList>(id) { it.withApp(3, null) }
        advanceUntilIdle()
        assertEquals(AppSlot(), viewModel.appList(id).slots[3])
    }

    @Test
    fun `two App Lists are configured independently`() = runTest {
        val (viewModel, first) = viewModelWithAppList()
        viewModel.onAddLauncherWidget(LauncherWidget.AppList(), GridPosition(0, 6))
        advanceUntilIdle()
        val second = viewModel.state.value.page!!.items.single { it.id != first }.id

        viewModel.onUpdateWidget<LauncherWidget.AppList>(second) { it.withApp(0, reader) }
        viewModel.onUpdateWidget<LauncherWidget.AppList>(second) { it.resizeAppSlots(1) }
        advanceUntilIdle()

        assertEquals(LauncherWidget.AppList(), viewModel.appList(first))
        assertEquals(listOf(AppSlot(reader)), viewModel.appList(second).slots)
    }
}
