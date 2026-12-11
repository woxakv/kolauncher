package io.github.woxakv.koreaderlauncher.designsystem.components

import io.github.woxakv.koreaderlauncher.designsystem.theme.KoColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KoButtonStyleTest {
    private val light = KoColors.Light
    private val dark = KoColors.Dark

    @Test
    fun `primary is an inverted outline with a bold label, not a fill`() {
        val s = koButtonStyle(KoButtonVariant.Primary, true, light)
        assertEquals(light.ink, s.outline)
        assertEquals(light.ink, s.label)
        assertTrue(s.bold)
    }

    @Test
    fun `secondary has a gray outline and a regular ink label`() {
        val s = koButtonStyle(KoButtonVariant.Secondary, true, light)
        assertEquals(light.gray500, s.outline)
        assertEquals(light.ink, s.label)
        assertFalse(s.bold)
    }

    @Test
    fun `text has no outline`() {
        assertNull(koButtonStyle(KoButtonVariant.Text, true, light).outline)
    }

    @Test
    fun `disabled buttons use the decorative gray label in every role`() {
        KoButtonVariant.values().forEach {
            assertEquals(light.gray300, koButtonStyle(it, false, light).label)
        }
    }

    @Test
    fun `dark mirrors light through the tokens`() {
        assertEquals(dark.ink, koButtonStyle(KoButtonVariant.Primary, true, dark).outline)
    }

    private val accent = io.github.woxakv.koreaderlauncher.designsystem.theme.KoAccent(
        androidx.compose.ui.graphics.Color(0xFF1565C0),
        androidx.compose.ui.graphics.Color.White,
    )

    @Test
    fun `an accent colours the outline and label of an enabled Primary, never a fill`() {
        val s = koButtonStyle(KoButtonVariant.Primary, true, light, accent)
        assertEquals(accent.color, s.outline)
        assertEquals(accent.color, s.label)
        assertTrue(s.bold)
        assertEquals(light.gray500, koButtonStyle(KoButtonVariant.Secondary, true, light, accent).outline)
        assertNull(koButtonStyle(KoButtonVariant.Text, true, light, accent).outline)
        assertEquals(light.gray300, koButtonStyle(KoButtonVariant.Primary, false, light, accent).label)
    }
}
