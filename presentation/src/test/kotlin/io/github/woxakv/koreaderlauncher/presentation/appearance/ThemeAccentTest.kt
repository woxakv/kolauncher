package io.github.woxakv.koreaderlauncher.presentation.appearance

import androidx.compose.ui.graphics.Color
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.presentation.settings.SystemAccentSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeAccentTest {
    private fun source(available: Boolean = true) = object : SystemAccentSource {
        override val available = available
        override fun systemColor(dark: Boolean): Int? = if (available) (if (dark) 0xD0BCFF else 0x6750A4) else null
    }

    @Test
    fun `Off draws no accent`() {
        assertNull(themeAccent(AppearanceSettings(accentColor = 0x1565C0), false, source()))
    }

    @Test
    fun `Custom uses the stored colour, which a dark enough colour keeps as is`() {
        val accent = themeAccent(AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x1565C0), false, source())!!
        assertEquals(Color(0xFF1565C0), accent.color)
        assertEquals(Color.White, accent.onColor)
    }

    @Test
    fun `System follows the theme and Custom with no colour draws nothing`() {
        val light = themeAccent(AppearanceSettings(accentMode = AccentMode.SYSTEM), false, source())!!
        val dark = themeAccent(AppearanceSettings(accentMode = AccentMode.SYSTEM), true, source())!!
        assertEquals(Color(0xFF6750A4), light.color)
        assertEquals(Color.Black, dark.onColor)
        assertNull(themeAccent(AppearanceSettings(accentMode = AccentMode.CUSTOM), false, source()))
    }

    @Test
    fun `System below Android 12 draws nothing`() {
        assertNull(themeAccent(AppearanceSettings(accentMode = AccentMode.SYSTEM), false, source(available = false)))
    }
}
