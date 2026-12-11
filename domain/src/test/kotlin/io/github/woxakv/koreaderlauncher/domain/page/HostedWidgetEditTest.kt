package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.widgets.FakeWidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HostedWidgetEditTest {

    private val grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)
    private val pageId = PageLayout.FIRST_PAGE_ID
    private val provider = WidgetProvider("com.example.weather", "com.example.weather.Widget", userSerial = 0)

    private var nextId = 0
    private val repository = InMemoryPageLayoutRepository()
    private val host = FakeWidgetHost()
    private val ids = ItemIdGenerator { "id-${nextId++}" }
    private val addLauncherWidget = AddLauncherWidgetUseCase(repository, ids)
    private val addHostedWidget = AddHostedWidgetUseCase(repository, host.asIdReleaser(), ids)
    private val moveItem = MoveItemUseCase(repository)
    private val resizeItem = ResizeItemUseCase(repository)
    private val removeItem = RemoveItemUseCase(repository, host.asIdReleaser())
    private val restackItem = RestackItemUseCase(repository)
    private val updateWidget = UpdateLauncherWidgetUseCase(repository)

    private val page get() = repository.state.value.pages.single { it.id == pageId }

    @Test
    fun `a Hosted widget lands at the preferred cell, sized to cover its minimum size`() = runTest {
        val appWidgetId = host.allocateId()

        val id = addHostedWidget(PageTarget(pageId, grid), HostedWidget(appWidgetId, provider), minWidthDp = 250, minHeightDp = 100, at = GridPosition(1, 2))

        val item = page.items.single()
        assertEquals(id, item.id)
        assertEquals(GridPosition(1, 2), GridPosition(item.col, item.row))
        assertEquals(6, item.spanX) // 250 dp over 48 dp cells needs 6
        assertEquals(3, item.spanY) // 100 dp needs 3
        assertEquals(HostedWidget(appWidgetId, provider), item.widget)
    }

    @Test
    fun `a Hosted widget wider than the grid is clamped to it, and is at least one cell`() = runTest {
        addHostedWidget(PageTarget(pageId, grid), HostedWidget(host.allocateId(), provider), minWidthDp = 1000, minHeightDp = 0)

        val item = page.items.single()
        assertEquals(8, item.spanX)
        assertEquals(1, item.spanY)
    }

    @Test
    fun `a Hosted widget with no room frees its widget id`() = runTest {
        val small = GridSpec(columns = 2, rows = 2, cellSizeDp = 48)
        addHostedWidget(PageTarget(pageId, small), HostedWidget(host.allocateId(), provider), 96, 96)
        val second = host.allocateId()

        val id = addHostedWidget(PageTarget(pageId, small), HostedWidget(second, provider), 48, 48)

        assertNull(id)
        assertEquals(1, page.items.size)
        assertTrue(second !in host.allocatedIds())
    }

    @Test
    fun `removing a Hosted widget frees its widget id`() = runTest {
        val appWidgetId = host.allocateId()
        val id = addHostedWidget(PageTarget(pageId, grid), HostedWidget(appWidgetId, provider), 96, 96)!!

        removeItem(PageTarget(pageId, grid).item(id))

        assertTrue(page.items.isEmpty())
        assertEquals(emptySet<Int>(), host.allocatedIds())
    }

    @Test
    fun `removing a Clock leaves widget ids alone`() = runTest {
        val appWidgetId = host.allocateId()
        addHostedWidget(PageTarget(pageId, grid), HostedWidget(appWidgetId, provider), 96, 96)
        val clock = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())!!

        removeItem(PageTarget(pageId, grid).item(clock))

        assertEquals(setOf(appWidgetId), host.allocatedIds())
    }

    @Test
    fun `Hosted widgets move, resize and restack like Launcher widgets`() = runTest {
        val id = addHostedWidget(PageTarget(pageId, grid), HostedWidget(host.allocateId(), provider), 96, 96)!!
        addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 5))

        moveItem(PageTarget(pageId, grid).item(id), 3, 4)
        resizeItem(PageTarget(pageId, grid).item(id), 4, 4)
        restackItem(PageTarget(pageId, grid).item(id), StackingAction.BRING_TO_FRONT)

        val item = page.items.single { it.id == id }
        assertEquals(GridPosition(3, 4), GridPosition(item.col, item.row))
        assertEquals(4 to 4, item.spanX to item.spanY)
        assertEquals(page.items.maxOf { it.zIndex }, item.zIndex)
    }
}
