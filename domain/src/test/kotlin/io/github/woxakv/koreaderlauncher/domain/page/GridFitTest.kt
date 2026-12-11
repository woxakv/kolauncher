package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins [fitsOnGrid]: which move/resize targets the Page grid accepts, and exactly what
 * `allowOverlap` does and doesn't lift. A drag that overlaps must commit, a drag off the grid must
 * still snap back, and automatic placement must still refuse to drop an item on another.
 */
class GridFitTest {

    private val columnCount = 6
    private val rowCount = 8

    /** The item being moved, plus one other sitting in the middle of the Page. */
    private val moving = item(col = 0, row = 0, spanX = 2, spanY = 2)
    private val occupant = item(col = 2, row = 2, spanX = 2, spanY = 2)
    private val items = listOf(moving, occupant)

    private fun fits(col: Int, row: Int, spanX: Int = 2, spanY: Int = 2, allowOverlap: Boolean) =
        fitsOnGrid(
            item = moving,
            col = col,
            row = row,
            spanX = spanX,
            spanY = spanY,
            items = items,
            columnCount = columnCount,
            rowCount = rowCount,
            allowOverlap = allowOverlap,
        )

    @Test
    fun `free space fits either way`() {
        assertTrue(fits(col = 4, row = 6, allowOverlap = false))
        assertTrue(fits(col = 4, row = 6, allowOverlap = true))
    }

    @Test
    fun `landing on another item is refused strictly and allowed when overlap is allowed`() {
        assertFalse(fits(col = 2, row = 2, allowOverlap = false))
        assertTrue(fits(col = 2, row = 2, allowOverlap = true))
    }

    @Test
    fun `clipping a corner of another item counts as overlap`() {
        assertFalse(fits(col = 1, row = 1, allowOverlap = false))
        assertTrue(fits(col = 1, row = 1, allowOverlap = true))
    }

    @Test
    fun `abutting an item is not overlapping it`() {
        assertTrue(fits(col = 0, row = 2, allowOverlap = false))
    }

    @Test
    fun `running off the right or bottom edge is refused even when overlap is allowed`() {
        assertFalse(fits(col = columnCount - 1, row = 0, allowOverlap = true))
        assertFalse(fits(col = 0, row = rowCount - 1, allowOverlap = true))
    }

    @Test
    fun `a negative origin is refused even when overlap is allowed`() {
        assertFalse(fits(col = -1, row = 0, allowOverlap = true))
        assertFalse(fits(col = 0, row = -1, allowOverlap = true))
    }

    @Test
    fun `a span below one cell is refused even when overlap is allowed`() {
        assertFalse(fits(col = 0, row = 0, spanX = 0, allowOverlap = true))
        assertFalse(fits(col = 0, row = 0, spanY = 0, allowOverlap = true))
    }

    /** The item's own current footprint never blocks it: a resize in place is not a self-collision. */
    @Test
    fun `an item is not tested against itself`() {
        assertTrue(fits(col = moving.col, row = moving.row, spanX = 1, spanY = 1, allowOverlap = false))
    }

    @Test
    fun `a footprint ending on the last cell fits`() {
        assertTrue(
            fitsOnGrid(
                item = moving,
                col = columnCount - 2,
                row = rowCount - 2,
                spanX = 2,
                spanY = 2,
                items = listOf(moving),
                columnCount = columnCount,
                rowCount = rowCount,
            ),
        )
    }
}

/** Pins [clampSpanYToGrid] and [clampSpanXToGrid]: only the grid edge limits a span, never a neighbour. */
class ClampSpanToGridTest {

    @Test
    fun `desired span is kept as-is when it fits within the grid`() {
        val target = item(col = 0, row = 0, spanX = 2, spanY = 2)
        assertEquals(4, clampSpanYToGrid(target, desiredSpanY = 4, rowCount = 8))
        assertEquals(4, clampSpanXToGrid(target, desiredSpanX = 4, columnCount = 6))
    }

    @Test
    fun `desired span is reduced to whatever is left between the item's origin and the grid edge`() {
        val target = item(col = 4, row = 6, spanX = 2, spanY = 2)
        assertEquals(2, clampSpanYToGrid(target, desiredSpanY = 5, rowCount = 8))
        assertEquals(2, clampSpanXToGrid(target, desiredSpanX = 5, columnCount = 6))
    }

    @Test
    fun `an item sitting exactly on the edge is still clamped to one cell, never zero`() {
        val target = item(col = 6, row = 8, spanX = 2, spanY = 2)
        assertEquals(1, clampSpanYToGrid(target, desiredSpanY = 5, rowCount = 8))
        assertEquals(1, clampSpanXToGrid(target, desiredSpanX = 5, columnCount = 6))
    }

    @Test
    fun `a desired span below one is still floored to one cell`() {
        val target = item(col = 0, row = 0, spanX = 2, spanY = 2)
        assertEquals(1, clampSpanYToGrid(target, desiredSpanY = 0, rowCount = 8))
        assertEquals(1, clampSpanXToGrid(target, desiredSpanX = 0, columnCount = 6))
    }

    @Test
    fun `neighbours are not a limit - only the grid edge is`() {
        val target = item(col = 0, row = 0, spanX = 2, spanY = 2)
        assertEquals(8, clampSpanYToGrid(target, desiredSpanY = 8, rowCount = 8))
        assertEquals(6, clampSpanXToGrid(target, desiredSpanX = 6, columnCount = 6))
    }
}
