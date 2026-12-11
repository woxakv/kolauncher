package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperInkTest {

    @Test
    fun `black on white is the maximum contrast and readable`() {
        assertEquals(21.0, PaperInk.contrast(0xFFFFFF, 0x000000), 0.01)
        assertTrue(PaperInk.isReadable(0xFFFFFF, 0x000000))
    }

    @Test
    fun `light gray text on white is not readable`() {
        assertFalse(PaperInk.isReadable(0xFFFFFF, 0xBBBBBB))
    }

    @Test
    fun `fixing a readable ink changes nothing`() {
        assertEquals(0x222222, PaperInk.fixInk(0xFFFFFF, 0x222222))
    }

    @Test
    fun `fixing darkens a pale ink on a light paper until it reads`() {
        val fixed = PaperInk.fixInk(0xFFFFFF, 0xBBBBBB)
        assertTrue(PaperInk.isReadable(0xFFFFFF, fixed))
        assertTrue("barely nudged, not jumped to black", fixed > 0x000000)
    }

    @Test
    fun `fixing lightens a dark ink on a dark paper`() {
        val fixed = PaperInk.fixInk(0x101820, 0x334455)
        assertTrue(PaperInk.isReadable(0x101820, fixed))
        assertTrue(fixed and 0xFF > 0x55)
    }

    @Test
    fun `an ink on a mid gray paper is fixed to something readable`() {
        val fixed = PaperInk.fixInk(0x777777, 0x777777)
        assertTrue(PaperInk.isReadable(0x777777, fixed))
    }

    @Test
    fun `the accent is read against a custom paper and ink`() {
        val onDarkPaper = AccentResolver.resolve(
            AccentMode.CUSTOM, null, 0x1565C0, dark = false, dynamicColorAvailable = false,
            paper = 0x101820, ink = 0xF0F0F0,
        ) as ResolvedAccent.Colour
        assertTrue(onDarkPaper.contrast >= AccentUse.MARK.minContrast)
    }
}
