package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** App List edits through the Page item use cases. */
class EditAppListTest {

    private val grid = GridSpec(columns = 6, rows = 10, cellSizeDp = 48)
    private val pageId = PageLayout.FIRST_PAGE_ID

    private var nextId = 0
    private val repository = InMemoryPageLayoutRepository()
    private val ids = ItemIdGenerator { "id-${nextId++}" }
    private val addLauncherWidget = AddLauncherWidgetUseCase(repository, ids)
    private val addHostedWidget = AddHostedWidgetUseCase(repository, WidgetHost.None.asIdReleaser(), ids)
    private val moveItem = MoveItemUseCase(repository)
    private val resizeItem = ResizeItemUseCase(repository)
    private val removeItem = RemoveItemUseCase(repository, WidgetHost.None.asIdReleaser())
    private val restackItem = RestackItemUseCase(repository)
    private val updateWidget = UpdateLauncherWidgetUseCase(repository)

    private val page get() = repository.state.value.pages.single { it.id == pageId }
    private fun item(id: String) = page.items.single { it.id == id }
    private fun appList(id: String) = item(id).widget as LauncherWidget.AppList

    private val reader = AppId("org.example.reader", "org.example.reader.Main", 0L)

    @Test
    fun `a new App List has four empty slots, one row each, as wide as the grid allows`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList(), at = GridPosition(0, 2))!!

        val item = item(id)
        assertEquals(LauncherWidget.AppList(), item.widget)
        assertEquals(GridPosition(0, 2), GridPosition(item.col, item.row))
        assertEquals(6, item.spanX)
        assertEquals(4, item.spanY)
    }

    @Test
    fun `an App List that doesn't fit is not added`() = runTest {
        val tiny = GridSpec(columns = 2, rows = 3, cellSizeDp = 48)
        addLauncherWidget(PageTarget(pageId, tiny), LauncherWidget.Clock())

        assertNull(addLauncherWidget(PageTarget(pageId, tiny), LauncherWidget.AppList()))
        assertEquals(1, page.items.size)
    }

    @Test
    fun `changing the slot count re-fits the list's length along its direction`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList(), at = GridPosition(0, 0))!!

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.resizeAppSlots(6) }

        assertEquals(6, appList(id).slots.size)
        assertEquals(6, item(id).spanY)
        assertEquals(6, item(id).spanX)
    }

    @Test
    fun `turning a list horizontal makes it one column per slot`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList(), at = GridPosition(0, 0))!!

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.copy(direction = ListDirection.HORIZONTAL) }

        assertEquals(4, item(id).spanX)
        assertEquals("the cross axis is left as it was", 4, item(id).spanY)
    }

    @Test
    fun `a re-fit never runs off the grid`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList(), at = GridPosition(0, 6))!!

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.resizeAppSlots(8) }

        assertEquals(8, appList(id).slots.size)
        assertEquals("rows 6 to 9 are all a 10-row grid has left", 4, item(id).spanY)
    }

    @Test
    fun `a manual resize is kept when only the alignment or a slot changes`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList(), at = GridPosition(0, 0))!!
        resizeItem(PageTarget(pageId, grid).item(id), spanX = 3, spanY = 2)

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) {
            it.copy(alignment = HorizontalAlignment.CENTER).withApp(0, reader).withCustomLabel(0, " Books ")
        }

        assertEquals(3 to 2, item(id).spanX to item(id).spanY)
        assertEquals(AppSlot(reader, customLabel = "Books"), appList(id).slots[0])
        assertEquals(HorizontalAlignment.CENTER, appList(id).alignment)
    }

    @Test
    fun `choosing another app for a slot drops its custom label, a blank rename restores the app's own`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList())!!
        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.withApp(1, reader).withCustomLabel(1, "Books") }

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.withCustomLabel(1, "  ") }
        assertEquals(AppSlot(reader), appList(id).slots[1])

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(id)) { it.withCustomLabel(1, "Books").withApp(1, null) }
        assertEquals(AppSlot(), appList(id).slots[1])
    }

    @Test
    fun `several App Lists are edited independently`() = runTest {
        val first = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList())!!
        val second = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.AppList())!!

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(second)) { it.withApp(0, reader) }

        assertEquals(AppSlot(), appList(first).slots[0])
        assertEquals(AppSlot(reader), appList(second).slots[0])
    }

    @Test
    fun `updateAppList leaves a Clock alone`() = runTest {
        val clock = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())!!

        updateWidget.update<LauncherWidget.AppList>(PageTarget(pageId, grid).item(clock)) { it.resizeAppSlots(2) }

        assertEquals(LauncherWidget.Clock(), item(clock).widget)
    }
}
