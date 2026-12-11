package io.github.woxakv.koreaderlauncher.domain.page

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveItemToPageTest {

    private val grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)

    private fun layout(first: List<PageItem>, second: List<PageItem> = emptyList()) = PageLayout(
        pages = listOf(Page("a", "A", first), Page("b", "B", second)),
        grid = grid,
        currentPageId = "a",
    )

    private fun PageLayout.items(pageId: String) = pages.single { it.id == pageId }.items

    @Test
    fun `the item lands at the clamped column in the same row when it is free`() {
        val moved = item(col = 3, row = 5, spanX = 2, spanY = 2, id = "m")
        val result = layout(listOf(moved)).movedToPage(PageTarget("a", grid), "m", PageStep.NEXT)!!

        assertTrue(result.items("a").isEmpty())
        val landed = result.items("b").single()
        assertEquals(GridPosition(0, 5), GridPosition(landed.col, landed.row))
        assertEquals(2, landed.spanX)
        assertEquals(2, landed.spanY)
        assertEquals("b", result.currentPageId)
    }

    @Test
    fun `going to the previous Page lands against the right edge`() {
        val moved = item(col = 0, row = 1, spanX = 3, spanY = 1, id = "m")
        val result = layout(listOf(item(0, 0, id = "x")), listOf(moved)).copy(currentPageId = "b")
            .movedToPage(PageTarget("b", grid), "m", PageStep.PREVIOUS)!!

        val landed = result.items("a").single { it.id == "m" }
        assertEquals(GridPosition(5, 1), GridPosition(landed.col, landed.row))
        assertEquals("a", result.currentPageId)
    }

    @Test
    fun `an occupied landing spot falls to the nearest free cell`() {
        val moved = item(col = 4, row = 4, spanX = 2, spanY = 2, id = "m")
        val blocker = item(col = 0, row = 4, spanX = 2, spanY = 2)
        val result = layout(listOf(moved), listOf(blocker)).movedToPage(PageTarget("a", grid), "m", PageStep.NEXT)!!

        val landed = result.items("b").single { it.id == "m" }
        assertEquals(GridPosition(2, 4), GridPosition(landed.col, landed.row))
    }

    @Test
    fun `the item keeps its id, widget and size, and is drawn on top on the new Page`() {
        val moved = item(col = 0, row = 0, spanX = 2, spanY = 3, id = "m").copy(widget = LauncherWidget.Clock(showDate = true))
        val other = item(col = 6, row = 0, zIndex = 4)
        val result = layout(listOf(moved), listOf(other)).movedToPage(PageTarget("a", grid), "m", PageStep.NEXT)!!

        val landed = result.items("b").single { it.id == "m" }
        assertEquals(LauncherWidget.Clock(showDate = true), landed.widget)
        assertEquals(2, landed.spanX)
        assertEquals(3, landed.spanY)
        assertEquals(5, landed.zIndex)
    }

    @Test
    fun `a hosted widget keeps its app widget id`() {
        val widget = HostedWidget(appWidgetId = 42, provider = WidgetProvider("p", "c", 0))
        val hosted = item(0, 0, id = "m").copy(widget = widget)
        val result = layout(listOf(hosted)).movedToPage(PageTarget("a", grid), "m", PageStep.NEXT)!!

        assertEquals(widget, result.items("b").single().widget)
    }

    @Test
    fun `no free space on the target leaves nothing to change`() {
        val moved = item(col = 0, row = 0, spanX = 2, spanY = 2, id = "m")
        val full = item(col = 0, row = 0, spanX = 8, spanY = 14)

        assertNull(layout(listOf(moved), listOf(full)).movedToPage(PageTarget("a", grid), "m", PageStep.NEXT))
    }

    @Test
    fun `the first Page has no previous and the last has no next`() {
        val two = layout(listOf(item(0, 0, id = "m")))

        assertNull(two.neighbourPageId("a", PageStep.PREVIOUS))
        assertEquals("b", two.neighbourPageId("a", PageStep.NEXT))
        assertNull(two.neighbourPageId("b", PageStep.NEXT))
        assertNull(two.movedToPage(PageTarget("a", grid), "m", PageStep.PREVIOUS))
    }

    @Test
    fun `an item wider than the grid is narrowed to fit`() {
        val wide = item(col = 0, row = 0, spanX = 8, spanY = 1, id = "m")
        val small = GridSpec(columns = 4, rows = 14, cellSizeDp = 48)
        val result = layout(listOf(wide)).copy(grid = small).movedToPage(PageTarget("a", small), "m", PageStep.NEXT)!!

        assertEquals(4, result.items("b").single().spanX)
    }

    @Test
    fun `an unknown item is not moved`() {
        assertNull(layout(listOf(item(0, 0, id = "m"))).movedToPage(PageTarget("a", grid), "zzz", PageStep.NEXT))
    }

    @Test
    fun `dragging a full cell past an edge steps to that side`() {
        assertEquals(PageStep.PREVIOUS, pageStepForDrag(col = 0, spanX = 2, columns = 8, dragCells = -1f))
        assertEquals(PageStep.NEXT, pageStepForDrag(col = 6, spanX = 2, columns = 8, dragCells = 1f))
        assertEquals(PageStep.NEXT, pageStepForDrag(col = 0, spanX = 8, columns = 8, dragCells = 1.2f))
    }

    @Test
    fun `a drag that stays inside, or only just touches an edge, steps nowhere`() {
        assertNull(pageStepForDrag(col = 0, spanX = 2, columns = 8, dragCells = -0.6f))
        assertNull(pageStepForDrag(col = 3, spanX = 2, columns = 8, dragCells = 3f))
        assertNull(pageStepForDrag(col = 3, spanX = 2, columns = 8, dragCells = -3f))
    }

    @Test
    fun `the use case reports moved and no room, and lands near where the item was`() = runTest {
        val repository = InMemoryPageLayoutRepository(
            layout(listOf(item(2, 5, id = "m")), listOf(item(0, 0, spanX = 8, spanY = 14))),
        )
        val useCase = MoveItemToPageUseCase(repository)
        val target = PageTarget("a", grid)

        assertEquals(MoveToPageResult.NO_ROOM, useCase(target, "m", "b"))
        assertEquals(1, repository.state.value.items("a").size)

        repository.update { it.copy(pages = it.pages.map { p -> if (p.id == "b") p.copy(items = emptyList()) else p }) }
        assertEquals(MoveToPageResult.MOVED, useCase(target, "m", "b"))
        assertEquals("b", repository.state.value.currentPageId)
        val landed = repository.state.value.items("b").single()
        assertEquals(2 to 5, landed.col to landed.row)
    }
}
