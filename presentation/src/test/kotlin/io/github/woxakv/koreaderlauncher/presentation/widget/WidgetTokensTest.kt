package io.github.woxakv.koreaderlauncher.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetTokensTest {

    @Test
    fun `the light ramp runs Gray100 Gray300 Gray500 Gray700 Ink`() {
        assertEquals(
            listOf(0xFFDDDDDD, 0xFF999999, 0xFF666666, 0xFF444444, 0xFF000000).map { it.toInt() },
            grayRamp(dark = false).toList(),
        )
    }

    @Test
    fun `the dark ramp mirrors the light one from near black to white`() {
        assertEquals(
            listOf(0xFF222222, 0xFF666666, 0xFF999999, 0xFFBBBBBB, 0xFFFFFFFF).map { it.toInt() },
            grayRamp(dark = true).toList(),
        )
    }

    @Test
    fun `the light widget is transparent with a translucent paper plate, ink text and a Gray100 track`() {
        val colours = widgetColours(dark = false)
        assertEquals(0, colours.background)
        assertEquals(0xCCFFFFFF.toInt(), colours.plate)
        assertEquals(0xFF000000.toInt(), colours.text)
        assertEquals(0xFF444444.toInt(), colours.secondaryText)
        assertEquals(0xFFDDDDDD.toInt(), colours.progressTrack)
    }

    @Test
    fun `the dark widget mirrors the light one`() {
        val colours = widgetColours(dark = true)
        assertEquals(0, colours.background)
        assertEquals(0xCC000000.toInt(), colours.plate)
        assertEquals(0xFFFFFFFF.toInt(), colours.text)
        assertEquals(0xFFBBBBBB.toInt(), colours.secondaryText)
        assertEquals(0xFF222222.toInt(), colours.progressTrack)
    }
}
