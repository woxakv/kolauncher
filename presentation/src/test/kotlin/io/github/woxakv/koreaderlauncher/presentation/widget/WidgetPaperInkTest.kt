package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoColors
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WidgetPaperInkTest {

    private val serifFonts = FontSettings(listOf(CustomFont("a", "Serif")), default = FontRef.Added("a"))
    private val monoFonts = FontSettings(listOf(CustomFont("b", "Mono")), default = FontRef.Added("b"))

    @After
    fun reset() = WidgetPaperInk.update(AppearanceSettings())

    @Test
    fun `the signature changes with the Reading text size so widgets redraw`() {
        val medium = WidgetPaperInk.signatureOf(AppearanceSettings())
        val large = WidgetPaperInk.signatureOf(
            AppearanceSettings(readingTextSize = io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize.LARGE),
        )
        assertNotEquals(medium, large)
        WidgetPaperInk.update(AppearanceSettings())
        assertEquals(medium, WidgetPaperInk.signature)
    }

    @Test
    fun `the signature changes with the Custom font so widgets redraw when it is set, changed or cleared`() {
        val none = WidgetPaperInk.signatureOf(AppearanceSettings())
        val serif = WidgetPaperInk.signatureOf(AppearanceSettings(fonts = serifFonts))
        val mono = WidgetPaperInk.signatureOf(AppearanceSettings(fonts = monoFonts))
        assertNotEquals(none, serif)
        assertNotEquals(serif, mono)
        WidgetPaperInk.update(AppearanceSettings(fonts = serifFonts))
        assertEquals(serif, WidgetPaperInk.signature)
        WidgetPaperInk.update(AppearanceSettings())
        assertEquals(none, WidgetPaperInk.signature)
    }

    @Test
    fun `with no custom colours the widgets draw the white and black defaults`() {
        WidgetPaperInk.update(AppearanceSettings())
        assertEquals(KoColors.Light, WidgetPaperInk.colours(dark = false))
        assertEquals(KoColors.Dark, WidgetPaperInk.colours(dark = true))
        assertEquals(widgetColours(dark = false).text, KoColors.Light.ink.toArgb())
    }

    @Test
    fun `a custom Paper and Ink reach the widget colours and the gray ramp`() {
        WidgetPaperInk.update(AppearanceSettings(lightPaper = 0xF4ECD8, lightInk = 0x222222))

        val colours = widgetColours(dark = false)
        assertEquals(Color(0xFF222222).toArgb(), colours.text)
        assertEquals(KoColors.derive(Color(0xFFF4ECD8), Color(0xFF222222)).gray700.toArgb(), colours.secondaryText)
        assertEquals(Color(0xFF222222).toArgb(), grayRamp(dark = false).last())
        // The Dark theme is untouched.
        assertEquals(KoColors.Dark, WidgetPaperInk.colours(dark = true))
    }

    @Test
    fun `an unset Ink keeps the default while a Paper is custom`() {
        WidgetPaperInk.update(AppearanceSettings(darkPaper = 0x101820))
        val dark = WidgetPaperInk.colours(dark = true)
        assertEquals(Color(0xFF101820), dark.paper)
        assertEquals(KoColors.Dark.ink, dark.ink)
    }

    @Test
    fun `the signature changes with the colours so cached bitmaps are redrawn`() {
        WidgetPaperInk.update(AppearanceSettings())
        val before = WidgetPaperInk.signature
        WidgetPaperInk.update(AppearanceSettings(lightInk = 0x333333))
        assertNotEquals(before, WidgetPaperInk.signature)
        assertEquals(WidgetPaperInk.signatureOf(AppearanceSettings(lightInk = 0x333333)), WidgetPaperInk.signature)
    }
}
