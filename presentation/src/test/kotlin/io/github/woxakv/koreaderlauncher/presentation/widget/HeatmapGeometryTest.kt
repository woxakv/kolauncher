package io.github.woxakv.koreaderlauncher.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeatmapGeometryTest {
    private fun HeatmapGeometry.width(columns: Int) = leftLabelPx + columns * (cellWidthPx + gapXPx)
    private fun HeatmapGeometry.height() = topLabelPx + 7 * (cellHeightPx + gapYPx)

    @Test
    fun `the heatmap fits inside the box it is given`() {
        for ((w, h) in listOf(684 to 190, 1000 to 1400, 1500 to 300, 300 to 1500, 200 to 200)) {
            val g = HeatmapGeometry.fitted(w, h, columns = 26)
            assertTrue("$w x $h wide: ${g.width(26)}", g.width(26) <= w)
            assertTrue("$w x $h high: ${g.height()}", g.height() <= h)
        }
    }

    @Test
    fun `cells are square in a box of any shape and for every range`() {
        for (columns in listOf(4, 13, 26, 52)) {
            for ((w, h) in listOf(684 to 190, 684 to 900, 1000 to 1400, 1500 to 200, 300 to 1500)) {
                val g = HeatmapGeometry.fitted(w, h, columns)
                assertEquals("$columns weeks in $w x $h", g.cellWidthPx, g.cellHeightPx)
            }
        }
    }

    @Test
    fun `a taller widget keeps the same square cells and leaves the room empty`() {
        val flat = HeatmapGeometry.fitted(684, 330, 26)
        val tall = HeatmapGeometry.fitted(684, 1200, 26)

        assertTrue(tall.cellHeightPx >= flat.cellHeightPx)
        assertEquals(tall.cellWidthPx, tall.cellHeightPx)
        assertTrue(tall.height() < 1200 - 100)
    }

    @Test
    fun `a wide short widget is set by its height`() {
        val short = HeatmapGeometry.fitted(1500, 200, 26)
        val shorter = HeatmapGeometry.fitted(1500, 100, 26)

        assertTrue(shorter.cellHeightPx < short.cellHeightPx)
    }

    @Test
    fun `a bigger widget draws bigger cells and labels`() {
        val small = HeatmapGeometry.fitted(684, 190, 26)
        val big = HeatmapGeometry.fitted(1368, 380, 26)
        assertTrue(big.cellWidthPx > small.cellWidthPx * 3 / 2)
        assertTrue(big.labelTextPx > small.labelTextPx * 3 / 2)
    }

    @Test
    fun `the Reading text size grows the labels and their room, not the cells`() {
        val medium = HeatmapGeometry.fitted(900, 400, 26, textScale = 1f)
        val extra = HeatmapGeometry.fitted(900, 400, 26, textScale = 1.7f)
        assertEquals(medium.labelTextPx * 1.7f, extra.labelTextPx, 0.01f)
        assertTrue(extra.leftLabelPx > medium.leftLabelPx)
        assertTrue(extra.cellWidthPx <= medium.cellWidthPx)
    }
}
