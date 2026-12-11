package io.github.woxakv.koreaderlauncher.presentation.stats

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartLabelFontTest {

    @Test
    fun `bold text on a font with no bold face is drawn with fake bold`() {
        assertTrue(needsFakeBold(FontWeight.Bold, typefaceIsBold = false))
    }

    @Test
    fun `a font that is already bold is not bolded twice`() {
        assertFalse(needsFakeBold(FontWeight.Bold, typefaceIsBold = true))
    }

    @Test
    fun `regular and medium weights are never fake bold`() {
        assertFalse(needsFakeBold(FontWeight.Normal, typefaceIsBold = false))
        assertFalse(needsFakeBold(FontWeight.Medium, typefaceIsBold = false))
        assertFalse(needsFakeBold(null, typefaceIsBold = false))
    }

    @Test
    fun `the label strip keeps its minimum height for small text`() {
        assertEquals(40f, labelAreaHeightPx(textSizePx = 22f), 0.001f)
    }

    @Test
    fun `the label strip grows with large text so labels are not clipped`() {
        assertEquals(90f, labelAreaHeightPx(textSizePx = 50f), 0.001f)
    }
}
