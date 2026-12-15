package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowStyleTest {

    @Test
    fun `the default is today's soft shadow`() {
        val style = AppearanceSettings().shadowStyle
        assertTrue(style.isDefault)
        assertEquals(0, style.offsetXDp)
        assertEquals(0, style.offsetYDp)
        assertEquals(null, style.blurDp)
        assertEquals(null, style.color)
    }

    @Test
    fun `setting any control makes the shadow a drawn offset shadow`() {
        assertFalse(ShadowStyle(offsetXDp = 4).isDefault)
        assertFalse(ShadowStyle(offsetYDp = 4).isDefault)
        assertFalse(ShadowStyle(blurDp = 0).isDefault)
        assertFalse(ShadowStyle(color = 0x222222).isDefault)
    }

    @Test
    fun `values are held to their ranges and the colour loses its alpha`() {
        val style = ShadowStyle(offsetXDp = 99, offsetYDp = -3, blurDp = 40, color = 0xFF112233.toInt()).coerced()
        assertEquals(ShadowStyle.MAX_OFFSET, style.offsetXDp)
        assertEquals(0, style.offsetYDp)
        assertEquals(ShadowStyle.MAX_BLUR, style.blurDp)
        assertEquals(0x112233, style.color)
    }

    @Test
    fun `an unset blur follows the shadow size`() {
        assertEquals(4, ShadowStyle().blurFor(sizeDp = 4))
        assertEquals(0, ShadowStyle(blurDp = 0).blurFor(sizeDp = 4))
    }

    @Test
    fun `a look carries the shadow style, so presets and saved looks keep it`() {
        val style = ShadowStyle(offsetXDp = 4, offsetYDp = 4, blurDp = 0, color = 0x222222)
        val look = AppearanceSettings(shadowDp = 2, shadowStyle = style).look()
        assertEquals(style, look.shadowStyle)
        assertTrue(AppearancePreset.SOFT.look.shadowStyle.isDefault)
    }
}
