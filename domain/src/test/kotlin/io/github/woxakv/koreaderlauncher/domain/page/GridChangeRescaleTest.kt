package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins [Page.rescaleForGrid]: how a layout made for one grid is shown on another, after a rotation
 * (fewer or more columns) or a cell-size change in Settings.
 */
class GridChangeRescaleTest {

    private val portrait = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)
    private val landscape = GridSpec(columns = 14, rows = 7, cellSizeDp = 48)

    @Test
    fun `the same grid leaves the page untouched`() {
        val page = Page("p", "Home", listOf(item(col = 2, row = 3, spanX = 4, spanY = 2)))

        assertSame(page, page.rescaleForGrid(from = portrait, to = portrait))
    }

    @Test
    fun `an item below the last row of a shorter grid is pulled up inside it`() {
        val page = Page("p", "Home", listOf(item(col = 0, row = 12, spanX = 8, spanY = 2)))

        val moved = page.rescaleForGrid(from = portrait, to = landscape).items.single()

        assertEquals(0, moved.col)
        assertEquals(5, moved.row)
        assertEquals(8, moved.spanX)
        assertEquals(2, moved.spanY)
    }

    @Test
    fun `items pulled onto each other by a shorter grid are pulled apart again`() {
        val upper = item(col = 0, row = 5, spanX = 4, spanY = 2)
        val lower = item(col = 0, row = 12, spanX = 4, spanY = 2)
        val page = Page("p", "Home", listOf(upper, lower))

        val (a, b) = page.rescaleForGrid(from = portrait, to = landscape).items

        assertEquals(5, a.row)
        assertFalse(a.overlaps(b))
        assertTrue(b.row + b.spanY <= landscape.rows && b.col + b.spanX <= landscape.columns)
    }

    @Test
    fun `a bigger cell size shrinks cell counts`() {
        val page = Page("p", "Home", listOf(item(col = 2, row = 4, spanX = 4, spanY = 2)))

        val rescaled = page.rescaleForGrid(
            from = GridSpec(columns = 8, rows = 14, cellSizeDp = 48),
            to = GridSpec(columns = 4, rows = 7, cellSizeDp = 96),
        ).items.single()

        assertEquals(1, rescaled.col)
        assertEquals(2, rescaled.row)
        assertEquals(2, rescaled.spanX)
        assertEquals(1, rescaled.spanY)
    }
}
