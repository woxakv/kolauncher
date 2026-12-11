package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Pins the rescale an item goes through when the grid cell size changes.
 *
 * The failure this guards against is silent: items are stored as cell counts, so an inverted ratio
 * still gives plausible integers, just at the wrong size. The earlier launcher's three Prefs-bound tests (a
 * one-time legacy migration and a screen-size column prediction) have no counterpart here.
 */
class GridItemRescaleTest {

    private val old = 80
    private val new = 48

    @Test
    fun `rescale multiplies cell counts by old over new cell size`() {
        // 80/48 = 1.6667: round(1*r)=2, round(2*r)=3, round(3*r)=5, round(1*r)=2
        val rescaled = item(col = 1, row = 2, spanX = 3, spanY = 1)
            .rescaleForCellSize(old, new, columnCount = 20, rowCount = 20)

        assertEquals(2, rescaled.col)
        assertEquals(3, rescaled.row)
        assertEquals(5, rescaled.spanX)
        assertEquals(2, rescaled.spanY)
    }

    @Test
    fun `a smaller cell grows cell counts rather than shrinking them`() {
        val original = item(col = 3, row = 4, spanX = 5, spanY = 3)

        val rescaled = original.rescaleForCellSize(old, new, columnCount = 30, rowCount = 30)

        assertTrue(rescaled.col > original.col)
        assertTrue(rescaled.row > original.row)
        assertTrue(rescaled.spanX > original.spanX)
        assertTrue(rescaled.spanY > original.spanY)
    }

    @Test
    fun `physical size and position are preserved to within one cell`() {
        val original = item(col = 2, row = 3, spanX = 4, spanY = 2)

        val rescaled = original.rescaleForCellSize(old, new, columnCount = 30, rowCount = 30)

        listOf(
            original.col * old to rescaled.col * new,
            original.row * old to rescaled.row * new,
            original.spanX * old to rescaled.spanX * new,
            original.spanY * old to rescaled.spanY * new,
        ).forEach { (beforeDp, afterDp) ->
            assertTrue("$beforeDp dp -> $afterDp dp", abs(beforeDp - afterDp) <= new)
        }
    }

    @Test
    fun `rescaled item is clamped inside the new grid bounds`() {
        // A full-width 5-column item would rescale to 8 columns on a 7-column grid.
        val rescaled = item(col = 0, row = 0, spanX = 5, spanY = 1)
            .rescaleForCellSize(old, new, columnCount = 7, rowCount = 10)

        assertEquals(7, rescaled.spanX)
        assertEquals(0, rescaled.col)
        assertTrue(rescaled.row + rescaled.spanY <= 10)
    }

    @Test
    fun `an item near the far edge stays inside the grid`() {
        val rescaled = item(col = 6, row = 8, spanX = 2, spanY = 2)
            .rescaleForCellSize(old, new, columnCount = 8, rowCount = 12)

        assertTrue(rescaled.col >= 0)
        assertTrue(rescaled.row >= 0)
        assertTrue(rescaled.col + rescaled.spanX <= 8)
        assertTrue(rescaled.row + rescaled.spanY <= 12)
    }

    @Test
    fun `rescaling to the same cell size changes nothing`() {
        val original = item(col = 1, row = 1, spanX = 2, spanY = 2)

        assertEquals(original, original.rescaleForCellSize(new, new, columnCount = 10, rowCount = 10))
    }

    @Test
    fun `rescale covers every item on every page`() {
        val pages = listOf(
            Page("p1", "Home", listOf(item(1, 1, 1, 1))),
            Page("p2", "Work", listOf(item(0, 2, 3, 1), item(2, 0, 1, 1))),
        )

        val rescaled = pages.rescaleForCellSize(old, new, columnCount = 20, rowCount = 20)

        assertEquals(listOf(1, 3, 1), pages.flatMap { page -> page.items.map { it.spanX } })
        assertEquals(listOf(2, 5, 2), rescaled.flatMap { page -> page.items.map { it.spanX } })
    }
}
