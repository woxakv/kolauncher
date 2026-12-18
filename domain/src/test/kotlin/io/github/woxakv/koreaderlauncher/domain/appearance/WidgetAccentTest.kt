package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetAccentTest {

    @Test
    fun `Off gives no accent in either theme`() {
        val accent = WidgetAccent.resolve(AccentMode.OFF, 0x1A73E8, 0x8AB4F8, 0xFF0000, dynamicColorAvailable = true)
        assertEquals(WidgetAccent.NONE, accent)
        assertNull(accent.forTheme(dark = false))
        assertNull(accent.forTheme(dark = true))
    }

    @Test
    fun `Custom is adjusted for each theme as a mark, darkened on Light`() {
        val accent = WidgetAccent.resolve(AccentMode.CUSTOM, null, null, 0xFFEB3B, dynamicColorAvailable = false)

        val light = accent.forTheme(dark = false)!!
        val dark = accent.forTheme(dark = true)!!
        assertTrue(AccentResolver.contrast(light, 0xFFFFFF) >= AccentUse.MARK.minContrast)
        assertTrue(AccentResolver.contrast(dark, 0x000000) >= AccentUse.MARK.minContrast)
        assertNotEquals(0xFFEB3B, light)
    }

    @Test
    fun `System uses the light system colour on Light and the dark one on Dark`() {
        val accent = WidgetAccent.resolve(AccentMode.SYSTEM, 0x0B57D0, 0xA8C7FA, null, dynamicColorAvailable = true)

        assertEquals(0x0B57D0, accent.forTheme(dark = false))
        assertEquals(0xA8C7FA, accent.forTheme(dark = true))
    }

    @Test
    fun `System without dynamic colour gives no accent`() {
        val accent = WidgetAccent.resolve(AccentMode.SYSTEM, 0x0B57D0, 0xA8C7FA, null, dynamicColorAvailable = false)
        assertEquals(WidgetAccent.NONE, accent)
    }

    @Test
    fun `Custom with no colour picked yet gives no accent`() {
        assertEquals(WidgetAccent.NONE, WidgetAccent.resolve(AccentMode.CUSTOM, null, null, null, dynamicColorAvailable = true))
    }

    private class Settings(initial: AppearanceSettings) : AppearanceSettingsRepository {
        val state = MutableStateFlow(initial)
        override val appearance: Flow<AppearanceSettings> = state
        override suspend fun setWidgetAccent(accent: WidgetAccent) { state.value = state.value.copy(widgetAccent = accent) }
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setHomeBackgroundOpacity(percent: Int) = Unit
        override suspend fun setDrawerBackgroundOpacity(percent: Int) = Unit
        override suspend fun updateFonts(change: (FontSettings) -> FontSettings) = TODO()
        override suspend fun setBackgroundImage(name: String?) = Unit
        override suspend fun setBackgroundImages(names: List<String>) = Unit
        override suspend fun setBackgroundRotation(rotation: BackgroundRotation) = Unit
        override suspend fun setBoldText(enabled: Boolean) = Unit
        override suspend fun setTextScale(scale: Float) = Unit
        override suspend fun setDrawerText(text: DrawerText) = Unit
        override suspend fun setLabelAlignment(alignment: HorizontalAlignment) = Unit
        override suspend fun setReduceAnimations(enabled: Boolean) = Unit
        override suspend fun setCardFill(dark: Boolean, color: Int?) = Unit
        override suspend fun setTextSize(role: TextRole, sp: Int) = Unit
        override suspend fun setCornerRadius(dp: Int) = Unit
        override suspend fun setBorderWidth(dp: Int) = Unit
        override suspend fun setShadow(dp: Int) = Unit
        override suspend fun setShadowStyle(style: ShadowStyle) = Unit
        override suspend fun setSavedPresets(presets: List<SavedPreset>) = Unit
        override suspend fun setPaper(dark: Boolean, color: Int?) = Unit
        override suspend fun setInk(dark: Boolean, color: Int?) = Unit
        override suspend fun setSlideBetweenPages(enabled: Boolean) = Unit
        override suspend fun setReadingTextSize(size: ReadingTextSize) = Unit
        override suspend fun setAccentMode(mode: AccentMode) = Unit
        override suspend fun setAccentColor(color: Int?) = Unit
    }

    @Test
    fun `syncing stores the resolved accent and says it changed`() = runTest {
        val settings = Settings(AppearanceSettings(accentMode = AccentMode.SYSTEM))

        val changed = SyncWidgetAccentUseCase(settings)(systemLight = 0x0B57D0, systemDark = 0xA8C7FA, dynamicColorAvailable = true)

        assertTrue(changed)
        assertEquals(WidgetAccent(0x0B57D0, 0xA8C7FA), settings.state.value.widgetAccent)
    }

    @Test
    fun `syncing the same accent again changes nothing, so no refresh is needed`() = runTest {
        val settings = Settings(AppearanceSettings(accentMode = AccentMode.SYSTEM))
        val sync = SyncWidgetAccentUseCase(settings)
        sync(0x0B57D0, 0xA8C7FA, true)

        assertFalse(sync(0x0B57D0, 0xA8C7FA, true))
    }

    @Test
    fun `a new wallpaper colour under System is picked up by the next sync`() = runTest {
        val settings = Settings(AppearanceSettings(accentMode = AccentMode.SYSTEM))
        val sync = SyncWidgetAccentUseCase(settings)
        sync(0x0B57D0, 0xA8C7FA, true)

        assertTrue(sync(0x146C2E, 0x7FD99A, true))
    }

    @Test
    fun `turning the Accent Off clears the stored accent`() = runTest {
        val settings = Settings(AppearanceSettings(widgetAccent = WidgetAccent(0x0B57D0, 0xA8C7FA)))

        assertTrue(SyncWidgetAccentUseCase(settings)(null, null, false))
        assertEquals(WidgetAccent.NONE, settings.state.value.widgetAccent)
    }
}
