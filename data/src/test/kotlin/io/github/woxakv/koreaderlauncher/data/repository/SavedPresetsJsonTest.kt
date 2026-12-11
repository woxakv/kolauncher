package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceLook
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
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
    fun `missing or damaged text gives no presets`() {
        assertEquals(emptyList<SavedPreset>(), decodeSavedPresets(null))
        assertEquals(emptyList<SavedPreset>(), decodeSavedPresets("{not json"))
    }
}
