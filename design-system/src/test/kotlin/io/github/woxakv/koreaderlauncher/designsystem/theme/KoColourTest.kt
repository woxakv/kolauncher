package io.github.woxakv.koreaderlauncher.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KoColourTest {

    @Test
    fun `primary and secondary colours convert to the expected hsv`() {
        assertEquals(KoHsv(0f, 1f, 1f), KoHsv.of(0xFF0000))
        assertEquals(KoHsv(120f, 1f, 1f), KoHsv.of(0x00FF00))
        assertEquals(KoHsv(240f, 1f, 1f), KoHsv.of(0x0000FF))
        assertEquals(KoHsv(60f, 1f, 1f), KoHsv.of(0xFFFF00))
        assertEquals(KoHsv(180f, 1f, 1f), KoHsv.of(0x00FFFF))
        assertEquals(KoHsv(300f, 1f, 1f), KoHsv.of(0xFF00FF))
    }

    @Test
    fun `black white and grays have no saturation`() {
        assertEquals(KoHsv(0f, 0f, 0f), KoHsv.of(0x000000))
        assertEquals(KoHsv(0f, 0f, 1f), KoHsv.of(0xFFFFFF))
        assertEquals(0f, KoHsv.of(0x808080).saturation, 0f)
    }

    @Test
    fun `hsv converts back to rgb`() {
        assertEquals(0xFF0000, KoHsv(0f, 1f, 1f).toRgb())
        assertEquals(0x00FF00, KoHsv(120f, 1f, 1f).toRgb())
        assertEquals(0x0000FF, KoHsv(240f, 1f, 1f).toRgb())
        assertEquals(0xFFFFFF, KoHsv(0f, 0f, 1f).toRgb())
        assertEquals(0x000000, KoHsv(200f, 0.5f, 0f).toRgb())
        assertEquals(0x800000, KoHsv(360f, 1f, 0.5f).toRgb())
    }

    @Test
    fun `rgb survives a round trip through hsv`() {
        listOf(0x1565C0, 0x00796B, 0x6B7300, 0xC24E00, 0xAD1457, 0x123456, 0xFEDCBA, 0x808080).forEach {
            assertEquals(it, KoHsv.of(it).toRgb())
        }
    }

    @Test
    fun `hue wraps around`() {
        assertEquals(KoHsv(30f, 1f, 1f).toRgb(), KoHsv(390f, 1f, 1f).toRgb())
        assertEquals(KoHsv(330f, 1f, 1f).toRgb(), KoHsv(-30f, 1f, 1f).toRgb())
    }

    @Test
    fun `hex is parsed with or without a hash and in any case`() {
        assertEquals(0x1565C0, parseHexColour("#1565C0"))
        assertEquals(0x1565C0, parseHexColour("1565c0"))
        assertEquals(0x1565C0, parseHexColour("  #1565c0 "))
    }

    @Test
    fun `anything that is not six hex digits is rejected`() {
        listOf("", "#", "#12345", "#1234567", "#12345G", "red", "#FFF").forEach { assertNull(it, parseHexColour(it)) }
    }

    @Test
    fun `hex is formatted as upper case with a hash and six digits`() {
        assertEquals("#1565C0", formatHexColour(0x1565C0))
        assertEquals("#00000A", formatHexColour(0x00000A))
        assertEquals("#FFFFFF", formatHexColour(0xFFFFFF))
    }
}
