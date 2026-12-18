package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Test

class FittedGridTest {
    // 4 columns of 48 dp would leave 40 px of an 232 px area unused; 3 rows of 48 leave 10 of 154.
    private val grid = FittedGrid(columns = 4, rows = 3, widthPx = 232, heightPx = 154)

    @Test
    fun `the cells together fill the whole area, with no band left over`() {
        val all = grid.bounds(col = 0, row = 0, spanX = 4, spanY = 3)

        assertEquals(GridBounds(0, 0, 232, 154), all)
    }

    @Test
    fun `neighbouring cells meet exactly, whatever the rounding`() {
        val first = grid.bounds(col = 0, row = 0, spanX = 1, spanY = 1)
        val second = grid.bounds(col = 1, row = 0, spanX = 1, spanY = 1)
        val third = FittedGrid(columns = 3, rows = 1, widthPx = 100, heightPx = 10)

        assertEquals(first.left + first.width, second.left)
        // 100 px over 3 columns: 33, 34, 33 pixels, but never a gap or an overlap.
        val widths = (0..2).map { third.bounds(it, 0, 1, 1) }
        assertEquals(0, widths[0].left)
        assertEquals(widths[0].left + widths[0].width, widths[1].left)
        assertEquals(widths[1].left + widths[1].width, widths[2].left)
        assertEquals(100, widths[2].left + widths[2].width)
    }

    @Test
    fun `the grid lines run from the first edge to the last edge of the area`() {
        assertEquals(0, grid.columnEdge(0))
        assertEquals(232, grid.columnEdge(4))
        assertEquals(154, grid.rowEdge(3))
    }

    @Test
    fun `a point is found in the column and row it falls in, and stays on the grid at its edge`() {
        assertEquals(0, grid.columnAt(0f))
        assertEquals(1, grid.columnAt(58f))
        assertEquals(3, grid.columnAt(232f))
        assertEquals(2, grid.rowAt(153f))
        assertEquals(0, grid.rowAt(-5f))
    }

    @Test
    fun `a drag is counted in whole cells of the fitted size`() {
        assertEquals(1, grid.cellsAcross(60f))
        assertEquals(0, grid.cellsAcross(20f))
        assertEquals(-1, grid.cellsDown(-60f))
    }
}
