package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAppearanceSettingsRepository(
    appearance: AppearanceSettings = AppearanceSettings(),
) : AppearanceSettingsRepository {

    override val appearance = MutableStateFlow(appearance)

    override suspend fun setThemeMode(mode: ThemeMode) = appearance.update { it.copy(theme = mode) }

    override suspend fun setHomeBackgroundOpacity(percent: Int) =
        appearance.update { it.copy(homeBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }

    override suspend fun setDrawerBackgroundOpacity(percent: Int) =
        appearance.update { it.copy(drawerBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }

    override suspend fun updateFonts(change: (FontSettings) -> FontSettings) = appearance.update { it.copy(fonts = change(it.fonts)) }

    override suspend fun setBackgroundImage(name: String?) = appearance.update { it.copy(backgroundImage = name) }
    override suspend fun setBackgroundImages(names: List<String>) = appearance.update { it.copy(backgroundImages = names) }
    override suspend fun setBackgroundRotation(rotation: io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation) = appearance.update { it.copy(backgroundRotation = rotation) }

    override suspend fun setBoldText(enabled: Boolean) = appearance.update { it.copy(boldText = enabled) }

    override suspend fun setTextScale(scale: Float) =
        appearance.update { it.copy(textScale = AppearanceSettings.coerceTextScale(scale)) }

    override suspend fun setDrawerText(text: DrawerText) =
        appearance.update { it.copy(drawerText = text) }

    override suspend fun setLabelAlignment(alignment: HorizontalAlignment) =
        appearance.update { it.copy(labelAlignment = alignment) }

    override suspend fun setReduceAnimations(enabled: Boolean) =
        appearance.update { it.copy(reduceAnimations = enabled) }

    override suspend fun setCardFill(dark: Boolean, color: Int?) =
        appearance.update { if (dark) it.copy(darkCardFill = color) else it.copy(lightCardFill = color) }

    override suspend fun setTextSize(role: TextRole, sp: Int) =
        appearance.update { it.copy(textSizes = it.textSizes.with(role, sp)) }

    override suspend fun setCornerRadius(dp: Int) =
        appearance.update { it.copy(cornerRadiusDp = AppearanceSettings.coerceCornerRadius(dp)) }

    override suspend fun setShadowStyle(style: io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle) =
        appearance.update { it.copy(shadowStyle = style.coerced()) }

    override suspend fun setShadow(dp: Int) =
        appearance.update { it.copy(shadowDp = AppearanceSettings.coerceShadow(dp)) }

    override suspend fun setSavedPresets(presets: List<io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset>) =
        appearance.update { it.copy(savedPresets = presets) }

    override suspend fun setBorderWidth(dp: Int) =
        appearance.update { it.copy(borderWidthDp = AppearanceSettings.coerceBorderWidth(dp)) }

    override suspend fun setPaper(dark: Boolean, color: Int?) =
        appearance.update { if (dark) it.copy(darkPaper = color) else it.copy(lightPaper = color) }

    override suspend fun setInk(dark: Boolean, color: Int?) =
        appearance.update { if (dark) it.copy(darkInk = color) else it.copy(lightInk = color) }

    override suspend fun setReadingTextSize(size: io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize) =
        appearance.update { it.copy(readingTextSize = size) }

    override suspend fun setSlideBetweenPages(enabled: Boolean) =
        appearance.update { it.copy(slideBetweenPages = enabled) }

    override suspend fun setAccentMode(mode: AccentMode) = appearance.update { it.copy(accentMode = mode) }

    override suspend fun setAccentColor(color: Int?) = appearance.update { it.copy(accentColor = color) }

    override suspend fun setWidgetAccent(accent: WidgetAccent) = appearance.update { it.copy(widgetAccent = accent) }
}
