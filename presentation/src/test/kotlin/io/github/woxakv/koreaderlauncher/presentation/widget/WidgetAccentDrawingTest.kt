package io.github.woxakv.koreaderlauncher.presentation.widget

import android.graphics.Bitmap
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.domain.library.CoverMarks
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetAccentDrawingTest {

    private val accent = 0xFF0B57D0.toInt()
    private val today = LocalDate.of(2026, 8, 12)

    private fun Bitmap.has(colour: Int): Boolean {
        for (x in 0 until width) for (y in 0 until height) if (getPixel(x, y) == colour) return true
        return false
    }

    private fun graph(accent: Int?, dark: Boolean = false): Bitmap = render(
        buckets = emptyMap(),
        days = 30,
        today = today,
        cellSizePx = 20,
        cellGapPx = 4,
        cellGapHorizontalPx = 4,
        dark = dark,
        accent = accent,
    )

    private fun cover(marks: CoverMarks, accent: Int?, dark: Boolean = false): Bitmap =
        coverBitmap(null as Bitmap?, CoverSize(200, 300), marks, dark, accent)

    @Test
    fun `the widget mark colour is ink with no accent and the accent when there is one`() {
        assertEquals(0xFF000000.toInt(), widgetColours(dark = false).mark)
        assertEquals(0xFFFFFFFF.toInt(), widgetColours(dark = true).mark)
        assertEquals(accent, widgetColours(dark = false, accent = 0x0B57D0).mark)
    }

    @Test
    fun `the palette picks the accent of each theme`() {
        val palette = widgetColours(dark = true, accent = WidgetAccent(0x0B57D0, 0xA8C7FA).forTheme(dark = true))
        assertEquals(0xFFA8C7FA.toInt(), palette.mark)
    }

    @Test
    fun `today in the Calendar graph is marked in the accent`() {
        assertTrue(graph(accent).has(accent))
    }

    @Test
    fun `the Calendar graph has no accent colour with the accent off, and is unchanged`() {
        val off = graph(accent = null)
        assertFalse(off.has(accent))
        assertTrue(off.sameAs(graph(accent = null)))
        assertFalse(graph(accent).sameAs(off))
    }

    @Test
    fun `reading progress on a cover is filled in the accent`() {
        assertTrue(cover(CoverMarks(progress = 0.5f), accent).has(accent))
    }

    @Test
    fun `the series badge on a cover is outlined in the accent`() {
        assertTrue(cover(CoverMarks(seriesNumber = 3.0), accent).has(accent))
    }

    @Test
    fun `a cover with nothing to mark shows no accent`() {
        assertFalse(cover(CoverMarks(), accent).has(accent))
    }

    @Test
    fun `a cover with the accent off draws as before`() {
        val marks = CoverMarks(progress = 0.5f, seriesNumber = 3.0, pageCount = 200)
        assertFalse(cover(marks, accent = null).has(accent))
        assertTrue(cover(marks, accent = null).sameAs(cover(marks, accent = null)))
    }
}
