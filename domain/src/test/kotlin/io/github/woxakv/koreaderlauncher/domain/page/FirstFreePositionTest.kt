package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pins [firstFreePosition], the one placement rule for anything the launcher places for the user:
 * a new widget and an item moved off a rounding collision.
 */
class FirstFreePositionTest {

    @Test
    fun `an empty page places at the origin`() {
        assertEquals(GridPosition(0, 0), firstFreePosition(emptyList(), 2, 2, columnCount = 4, rowCount = 4))
    }

    @Test
    fun `the search is row-major and skips occupied cells`() {
        val items = listOf(item(col = 0, row = 0, spanX = 2, spanY = 1))
        assertEquals(GridPosition(2, 0), firstFreePosition(items, 2, 1, columnCount = 4, rowCount = 4))
    }

    @Test
    fun `a footprint too wide for what is left of a row goes to the next row`() {
        val items = listOf(item(col = 0, row = 0, spanX = 3, spanY = 1))
        assertEquals(GridPosition(0, 1), firstFreePosition(items, 2, 1, columnCount = 4, rowCount = 4))
    }

    @Test
    fun `a free preferred cell wins over the row-major search`() {
        val position = firstFreePosition(
            emptyList(), 1, 1, columnCount = 4, rowCount = 4, preferred = GridPosition(3, 2),
        )
        assertEquals(GridPosition(3, 2), position)
    }

    @Test
    fun `an occupied preferred cell falls back to the search`() {
        val items = listOf(item(col = 3, row = 2))
        val position = firstFreePosition(
            items, 1, 1, columnCount = 4, rowCount = 4, preferred = GridPosition(3, 2),
        )
        assertEquals(GridPosition(0, 0), position)
    }

    @Test
    fun `a preferred cell that would run off the grid falls back to the search`() {
        val position = firstFreePosition(
            emptyList(), 2, 1, columnCount = 4, rowCount = 4, preferred = GridPosition(3, 0),
        )
        assertEquals(GridPosition(0, 0), position)
    }

    @Test
    fun `a full page has no free position`() {
        val items = listOf(item(col = 0, row = 0, spanX = 4, spanY = 4))
        assertNull(firstFreePosition(items, 1, 1, columnCount = 4, rowCount = 4))
    }

    @Test
    fun `a footprint bigger than the grid has no free position`() {
        assertNull(firstFreePosition(emptyList(), 5, 1, columnCount = 4, rowCount = 4))
    }
}
