package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Pins [cycleSelection]: which of several overlapping items a tap picks, and how repeated taps at
 * the same place walk down the stack.
 */
class TapCycleTest {

    private val slop = 8

    /** Three items stacked on the same cells, handed over in an order that is not the stack order. */
    private val bottom = item(col = 0, row = 0, spanX = 2, spanY = 2, zIndex = 0)
    private val middle = item(col = 0, row = 0, spanX = 2, spanY = 2, zIndex = 5)
    private val top = item(col = 0, row = 0, spanX = 2, spanY = 2, zIndex = 9)
    private val stack = listOf(middle, top, bottom)

    private val point = TapPoint(100, 100)

    /** One tap, then [taps] - 1 more at the same point; returns every item selected along the way. */
    private fun tapRepeatedly(candidates: List<PageItem>, taps: Int): List<PageItem?> {
        var previous: TapPoint? = null
        var index = 0
        return (1..taps).map {
            val result = cycleSelection(candidates, point, previous, index, slop)
            previous = point
            index = result.index
            result.selected
        }
    }

    @Test
    fun `first tap selects the topmost item regardless of list order`() {
        val result = cycleSelection(stack, point, previousTapPoint = null, previousCycleIndex = 0, touchSlopPx = slop)
        assertEquals(0, result.index)
        assertSame(top, result.selected)
    }

    @Test
    fun `repeated taps at the same point walk down the stack and wrap around`() {
        assertEquals(listOf(top, middle, bottom, top, middle), tapRepeatedly(stack, taps = 5))
    }

    @Test
    fun `a tap at a different point resets to the topmost item`() {
        val first = cycleSelection(stack, point, null, 0, slop)
        val second = cycleSelection(stack, point, point, first.index, slop)
        assertSame("second tap should have moved down the stack", middle, second.selected)

        val elsewhere = TapPoint(point.x + slop * 10, point.y)
        val third = cycleSelection(stack, elsewhere, point, second.index, slop)
        assertEquals(0, third.index)
        assertSame(top, third.selected)
    }

    @Test
    fun `a tap within touch slop counts as the same place`() {
        val nudged = TapPoint(point.x + slop - 1, point.y)
        val result = cycleSelection(stack, nudged, point, previousCycleIndex = 0, touchSlopPx = slop)
        assertEquals(1, result.index)
        assertSame(middle, result.selected)
    }

    /** Slop is a radius, not a per-axis budget. */
    @Test
    fun `a diagonal nudge past touch slop is a different place`() {
        val nudged = TapPoint(point.x + slop, point.y + slop)
        val result = cycleSelection(stack, nudged, point, previousCycleIndex = 0, touchSlopPx = slop)
        assertEquals(0, result.index)
        assertSame(top, result.selected)
    }

    @Test
    fun `a single item under the finger stays selected however often it is tapped`() {
        assertEquals(listOf(top, top, top), tapRepeatedly(listOf(top), taps = 3))
    }

    @Test
    fun `a tap that hits nothing selects nothing`() {
        val result = cycleSelection(emptyList(), point, point, previousCycleIndex = 2, touchSlopPx = slop)
        assertEquals(0, result.index)
        assertNull(result.selected)
    }

    /** Of two items tied on zIndex the later stored one paints on top, so it is offered first. */
    @Test
    fun `items tied on zIndex are offered in reverse stored order`() {
        val first = item(col = 0, row = 0, zIndex = 3)
        val second = item(col = 0, row = 0, zIndex = 3)
        assertEquals(listOf(second, first), tapRepeatedly(listOf(first, second), taps = 2))
    }

    /** The previous index is advisory: the Page can change between two taps. */
    @Test
    fun `a stale previous index is wrapped instead of indexed with`() {
        val stale = cycleSelection(stack, point, point, previousCycleIndex = 97, touchSlopPx = slop)
        assertEquals((97 + 1) % 3, stale.index)
        assertSame(bottom, stale.selected)

        val negative = cycleSelection(stack, point, point, previousCycleIndex = -4, touchSlopPx = slop)
        assertEquals(0, negative.index)
        assertSame(top, negative.selected)
    }
}
