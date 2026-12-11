package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the half of a Page rescale that tells an intentional overlap (the user dropped one widget
 * on another) from an accidental one (whole-cell rounding pushed two neighbours into each other).
 * Only the accidental one may be moved.
 */
class RescaleOverlapPreservationTest {

    private val old = 80
    private val new = 48

    /** Local restatement of overlap, so the test doesn't assert via the code under test. */
    private fun overlap(a: PageItem, b: PageItem): Boolean =
        a.col < b.col + b.spanX && b.col < a.col + a.spanX &&
            a.row < b.row + b.spanY && b.row < a.row + a.spanY

    @Test
    fun `a pre-existing overlap survives while a rounding-introduced one is resolved`() {
        // A and B overlap before the rescale. C and D are merely adjacent at cols 1 and 2, which the
        // 80dp -> 48dp ratio turns into an overlap: D must be moved off C.
        val page = Page(
            "p1",
            "Home",
            listOf(
                item(col = 0, row = 0, spanX = 2, spanY = 2),
                item(col = 1, row = 1, spanX = 2, spanY = 2),
                item(col = 1, row = 5, spanX = 1, spanY = 1),
                item(col = 2, row = 5, spanX = 1, spanY = 1),
            ),
        )

        val items = listOf(page)
            .rescaleForCellSize(old, new, columnCount = 10, rowCount = 12)
            .single()
            .items
        val (a, b, c, d) = items

        assertTrue("intentional A/B overlap must survive the rescale", overlap(a, b))
        assertEquals(2, c.col)
        assertEquals(8, c.row)
        assertFalse("rounding-introduced C/D overlap must be resolved", overlap(c, d))
        items.filter { it.id != d.id }.forEach { assertFalse(overlap(it, d)) }
        assertTrue(d.col >= 0 && d.col + d.spanX <= 10)
        assertTrue(d.row >= 0 && d.row + d.spanY <= 12)
    }

    @Test
    fun `an item can keep one overlap and shed another, because the set is keyed by pair`() {
        val page = Page(
            "p1",
            "Home",
            listOf(
                item(col = 0, row = 0, spanX = 2, spanY = 2),
                item(col = 1, row = 0, spanX = 1, spanY = 1),
                item(col = 2, row = 0, spanX = 1, spanY = 1),
            ),
        )

        val items = listOf(page)
            .rescaleForCellSize(old, new, columnCount = 10, rowCount = 12)
            .single()
            .items
        val (a, b, e) = items

        assertTrue("A/B overlapped before the rescale, so it must still overlap", overlap(a, b))
        assertEquals(2, b.col)
        assertEquals(0, b.row)
        assertFalse("the new B/E overlap must be resolved", overlap(b, e))
        assertFalse(overlap(a, e))
    }
}
