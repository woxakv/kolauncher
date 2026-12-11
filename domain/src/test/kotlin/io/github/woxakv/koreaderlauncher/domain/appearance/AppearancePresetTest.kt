package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppearancePresetTest {
    @Test
    fun `the default settings are not a preset`() {
        assertNull(AppearancePreset.matching(AppearanceSettings()))
    }

    @Test
    fun `each preset's look is recognised as that preset`() {
        for (preset in AppearancePreset.entries) {
            val l = preset.look
            val settings = AppearanceSettings(
                lightPaper = l.lightPaper, lightInk = l.lightInk, darkPaper = l.darkPaper, darkInk = l.darkInk,
                lightCardFill = l.lightCardFill, darkCardFill = l.darkCardFill,
                cornerRadiusDp = l.cornerRadiusDp, borderWidthDp = l.borderWidthDp, shadowDp = l.shadowDp,
                accentMode = l.accentMode, accentColor = l.accentColor,
            )
            assertEquals(preset, AppearancePreset.matching(settings))
        }
    }

    @Test
    fun `editing one value makes the look custom, and the theme does not matter`() {
        val l = AppearancePreset.SOFT.look
        val soft = AppearanceSettings(
            lightPaper = l.lightPaper, lightInk = l.lightInk, darkPaper = l.darkPaper, darkInk = l.darkInk,
            lightCardFill = l.lightCardFill, darkCardFill = l.darkCardFill,
            cornerRadiusDp = l.cornerRadiusDp, borderWidthDp = l.borderWidthDp, shadowDp = l.shadowDp, accentMode = l.accentMode,
        )
        assertEquals(AppearancePreset.SOFT, AppearancePreset.matching(soft.copy(theme = ThemeMode.DARK, boldText = true)))
        assertNull(AppearancePreset.matching(soft.copy(cornerRadiusDp = 12)))
    }
}
