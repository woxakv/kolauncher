package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceLook
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedPresetsJsonTest {
    @Test
    fun `saved presets survive being stored and read back`() {
        val presets = listOf(
            SavedPreset("a", "Mine", AppearanceLook(lightPaper = 0xF0F0F0, cornerRadiusDp = 12, shadowDp = 3, accentMode = AccentMode.CUSTOM, accentColor = 0x2B5C9E)),
            SavedPreset("b", "Plain", AppearanceLook()),
        )
        assertEquals(presets, decodeSavedPresets(encodeSavedPresets(presets)))
    }

    @Test
    fun `a saved look keeps its shadow style, and one saved before it reads as the soft default`() {
        val style = ShadowStyle(offsetXDp = 4, offsetYDp = 4, blurDp = 0, color = 0x222222)
        val kept = decodeSavedPresets(encodeSavedPresets(listOf(SavedPreset("a", "Hard", AppearanceLook(shadowDp = 2, shadowStyle = style)))))
        assertEquals(style, kept.single().look.shadowStyle)

        val old = """[{"id":"a","name":"Old","shadowDp":3}]"""
        assertEquals(ShadowStyle(), decodeSavedPresets(old).single().look.shadowStyle)
    }

    @Test
    fun `missing or damaged text gives no presets`() {
        assertEquals(emptyList<SavedPreset>(), decodeSavedPresets(null))
        assertEquals(emptyList<SavedPreset>(), decodeSavedPresets("{not json"))
    }
}
