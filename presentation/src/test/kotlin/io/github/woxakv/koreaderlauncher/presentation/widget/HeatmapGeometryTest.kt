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
    fun `a taller widget gets taller cells, up to twice the width`() {
        val flat = HeatmapGeometry.fitted(684, 190, 26)
        val tall = HeatmapGeometry.fitted(684, 900, 26)
        assertTrue(tall.cellHeightPx > flat.cellHeightPx)
        assertTrue(tall.cellHeightPx <= tall.cellWidthPx * 2 + 2)
    }

    @Test
    fun `a wide short widget keeps square cells`() {
        val g = HeatmapGeometry.fitted(1500, 200, 26)
        assertTrue(kotlin.math.abs(g.cellWidthPx - g.cellHeightPx) <= 1)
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
