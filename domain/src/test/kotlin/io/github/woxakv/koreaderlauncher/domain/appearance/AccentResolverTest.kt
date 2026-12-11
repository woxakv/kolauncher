package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentResolverTest {

    private val white = 0xFFFFFF
    private val black = 0x000000

    private fun custom(
        color: Int,
        dark: Boolean = false,
        use: AccentUse = AccentUse.MARK,
    ) = AccentResolver.resolve(
        mode = AccentMode.CUSTOM,
        systemColor = null,
        customColor = color,
        dark = dark,
        dynamicColorAvailable = true,
        use = use,
    )

    private fun ResolvedAccent.colour() = this as ResolvedAccent.Colour

    @Test
    fun `Off gives no accent, whatever else is set`() {
        val resolved = AccentResolver.resolve(AccentMode.OFF, 0x6750A4, 0x0000FF, dark = false, dynamicColorAvailable = true)

        assertEquals(ResolvedAccent.None, resolved)
    }

    @Test
    fun `a colour that already passes is kept as picked`() {
        val resolved = custom(0x0000FF).colour()

        assertEquals(0x0000FF, resolved.color)
    }

    @Test
    fun `a pale colour is darkened in Light until it passes 4_5 to 1 on Paper`() {
        val resolved = custom(0xFFE082).colour()

        assertTrue(resolved.contrast >= 4.5)
        assertEquals(resolved.contrast, AccentResolver.contrast(resolved.color, white), 1e-9)
        assertTrue(AccentResolver.luminance(resolved.color) < AccentResolver.luminance(0xFFE082))
        // Barely adjusted: not pushed all the way to black.
        assertTrue(resolved.contrast < 5.0)
    }

    @Test
    fun `a dark colour is lightened in Dark until it passes 4_5 to 1 on Ink`() {
        val resolved = custom(0x1A237E, dark = true).colour()

        assertTrue(AccentResolver.contrast(resolved.color, black) >= 4.5)
        assertTrue(AccentResolver.luminance(resolved.color) > AccentResolver.luminance(0x1A237E))
    }

    @Test
    fun `text-sized accent needs 7 to 1 on e-ink`() {
        val mark = custom(0x2196F3).colour()
        val text = custom(0x2196F3, use = AccentUse.TEXT).colour()

        assertTrue(mark.contrast >= 4.5)
        assertTrue(text.contrast >= 7.0)
        assertTrue(AccentResolver.luminance(text.color) < AccentResolver.luminance(mark.color))
    }

    @Test
    fun `the adjustment keeps the hue family`() {
        val resolved = custom(0xFFC0C0).colour()

        val red = (resolved.color shr 16) and 0xFF
        val green = (resolved.color shr 8) and 0xFF
        val blue = resolved.color and 0xFF
        assertTrue(red > green && red > blue)
    }

    @Test
    fun `text on an accent fill is whichever of black and white passes`() {
        val darkFill = custom(0x0D47A1).colour()
        val paleFillInDark = custom(0xFFE082, dark = true).colour()

        assertEquals(white, darkFill.onAccent)
        assertEquals(black, paleFillInDark.onAccent)
        assertTrue(AccentResolver.contrast(darkFill.color, darkFill.onAccent) >= 4.5)
        assertTrue(AccentResolver.contrast(paleFillInDark.color, paleFillInDark.onAccent) >= 4.5)
    }

    @Test
    fun `System uses the system colour, adjusted, when dynamic colour exists`() {
        val resolved = AccentResolver.resolve(AccentMode.SYSTEM, 0xFFE082, customColor = 0x0000FF, dark = false, dynamicColorAvailable = true).colour()

        assertTrue(resolved.contrast >= 4.5)
        assertTrue(AccentResolver.luminance(resolved.color) < AccentResolver.luminance(0xFFE082))
    }

    @Test
    fun `below Android 12 System is unavailable and gives none`() {
        val resolved = AccentResolver.resolve(AccentMode.SYSTEM, systemColor = null, customColor = 0x0000FF, dark = false, dynamicColorAvailable = false)

        assertEquals(ResolvedAccent.None, resolved)
        assertTrue(!AccentResolver.isAvailable(AccentMode.SYSTEM, dynamicColorAvailable = false))
        assertTrue(AccentResolver.isAvailable(AccentMode.CUSTOM, dynamicColorAvailable = false))
    }

    @Test
    fun `Custom still works below Android 12`() {
        val resolved = AccentResolver.resolve(AccentMode.CUSTOM, null, 0x0000FF, dark = false, dynamicColorAvailable = false)

        assertEquals(0x0000FF, resolved.colour().color)
    }

    @Test
    fun `Custom without a colour gives none`() {
        assertEquals(
            ResolvedAccent.None,
            AccentResolver.resolve(AccentMode.CUSTOM, null, null, dark = false, dynamicColorAvailable = true),
        )
    }

    @Test
    fun `white in Light and black in Dark still resolve to a passing accent`() {
        assertTrue(custom(white).colour().contrast >= 4.5)
        assertTrue(custom(black, dark = true).colour().contrast >= 4.5)
    }

    @Test
    fun `hex is parsed with or without the hash and in either case`() {
        assertEquals(0x1A2B3C, AccentResolver.parseHex("#1a2b3c"))
        assertEquals(0x1A2B3C, AccentResolver.parseHex("1A2B3C"))
        assertEquals(0x1A2B3C, AccentResolver.parseHex("  #1A2B3C "))
    }

    @Test
    fun `an invalid hex is rejected`() {
        listOf("", "#", "#12345", "#1234567", "#GGGGGG", "blue", "#12 456", "0x1A2B3C").forEach {
            assertNull(it, AccentResolver.parseHex(it))
        }
    }

    @Test
    fun `a colour formats back to upper-case hex`() {
        assertEquals("#1A2B3C", AccentResolver.formatHex(0x1A2B3C))
        assertEquals("#00000F", AccentResolver.formatHex(0x00000F))
    }
}
