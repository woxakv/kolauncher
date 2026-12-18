package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ApplyEinkPresetUseCaseTest {

    /** Records every write, so the test can tell what the preset touched and what it left alone. */
    private class RecordingSettings : AppearanceSettingsRepository {
        val writes = mutableListOf<String>()

        override val appearance: Flow<AppearanceSettings> = emptyFlow()
        override suspend fun setThemeMode(mode: ThemeMode) { writes += "theme=$mode" }
        override suspend fun setHomeBackgroundOpacity(percent: Int) { writes += "homeBackgroundOpacity=$percent" }
        override suspend fun setDrawerBackgroundOpacity(percent: Int) { writes += "drawerBackgroundOpacity=$percent" }
        override suspend fun updateFonts(change: (FontSettings) -> FontSettings) { writes += "fonts" }
        override suspend fun setBackgroundImage(name: String?) = Unit
        override suspend fun setBackgroundImages(names: List<String>) = Unit
        override suspend fun setBackgroundRotation(rotation: BackgroundRotation) = Unit

        override suspend fun setBoldText(enabled: Boolean) { writes += "boldText=$enabled" }
        override suspend fun setTextScale(scale: Float) { writes += "textScale=$scale" }
        override suspend fun setDrawerText(text: DrawerText) { writes += "drawerText" }
        override suspend fun setLabelAlignment(alignment: HorizontalAlignment) { writes += "labelAlignment=$alignment" }
        override suspend fun setReduceAnimations(enabled: Boolean) { writes += "reduceAnimations=$enabled" }
        override suspend fun setCardFill(dark: Boolean, color: Int?) { writes += "cardFill" }
        override suspend fun setTextSize(role: TextRole, sp: Int) { writes += "textSize" }
        override suspend fun setCornerRadius(dp: Int) { writes += "cornerRadius" }
        override suspend fun setBorderWidth(dp: Int) { writes += "borderWidth" }
        override suspend fun setShadow(dp: Int) { writes += "shadow" }
        override suspend fun setShadowStyle(style: ShadowStyle) { writes += "shadowStyle" }
        override suspend fun setSavedPresets(presets: List<SavedPreset>) { writes += "savedPresets" }
        override suspend fun setPaper(dark: Boolean, color: Int?) { writes += "paper" }
        override suspend fun setInk(dark: Boolean, color: Int?) { writes += "ink" }
        override suspend fun setSlideBetweenPages(enabled: Boolean) { writes += "slideBetweenPages=$enabled" }
        override suspend fun setReadingTextSize(size: ReadingTextSize) { writes += "readingTextSize=$size" }
        override suspend fun setAccentMode(mode: AccentMode) { writes += "accentMode=$mode" }
        override suspend fun setAccentColor(color: Int?) { writes += "accentColor=$color" }
        override suspend fun setWidgetAccent(accent: WidgetAccent) { writes += "widgetAccent=$accent" }
    }

    @Test
    fun `the E-ink preset writes reduced animations, a solid background, Light and bold text, and nothing else`() = runTest {
        val settings = RecordingSettings()

        ApplyEinkPresetUseCase(
            SetReduceAnimationsUseCase(settings),
            SetHomeBackgroundOpacityUseCase(settings),
            SetDrawerBackgroundOpacityUseCase(settings),
            SetThemeUseCase(settings),
            SetBoldTextUseCase(settings),
        )()

        assertEquals(
            setOf(
                "reduceAnimations=true",
                "homeBackgroundOpacity=100",
                "drawerBackgroundOpacity=100",
                "theme=LIGHT",
                "boldText=true",
            ),
            settings.writes.toSet(),
        )
        assertEquals(5, settings.writes.size)
    }
}
