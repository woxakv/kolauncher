package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.Flow

/**
 * Where the appearance settings are kept, each under its own key. Write them through the
 * appearance use cases (AppearanceUseCases.kt) rather than these setters.
 */
interface AppearanceSettingsRepository {
    val appearance: Flow<AppearanceSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Clamped to AppearanceSettings' opacity range. */
    suspend fun setHomeBackgroundOpacity(percent: Int)

    suspend fun setDrawerBackgroundOpacity(percent: Int)

    /** The Custom fonts and their assignments, changed in one write. */
    suspend fun updateFonts(change: (FontSettings) -> FontSettings)

    /** Null goes back to no picture. */
    suspend fun setBackgroundImage(name: String?)

    /** Replaces the list of Background pictures, in order. */
    suspend fun setBackgroundImages(names: List<String>)

    suspend fun setBackgroundRotation(rotation: BackgroundRotation)

    suspend fun setBoldText(enabled: Boolean)

    /** Clamped to AppearanceSettings' text scale range. */
    suspend fun setTextScale(scale: Float)

    suspend fun setLabelAlignment(alignment: HorizontalAlignment)

    suspend fun setDrawerText(text: DrawerText)

    suspend fun setReduceAnimations(enabled: Boolean)

    suspend fun setSlideBetweenPages(enabled: Boolean)

    suspend fun setReadingTextSize(size: ReadingTextSize)

    /** A 0xRRGGBB Paper for the Light or Dark theme (alpha is dropped); null restores the default. */
    suspend fun setPaper(dark: Boolean, color: Int?)

    /** A 0xRRGGBB Card fill for the Light or Dark theme (alpha is dropped); null restores Paper. */
    suspend fun setCardFill(dark: Boolean, color: Int?)

    /** A 0xRRGGBB Ink for the Light or Dark theme (alpha is dropped); null restores the default. */
    suspend fun setInk(dark: Boolean, color: Int?)

    /** Clamped to AppearanceSettings' corner radius range. */
    suspend fun setCornerRadius(dp: Int)

    /** Clamped to AppearanceSettings' border width range; 0 draws no outline. */
    suspend fun setBorderWidth(dp: Int)

    /** Clamped to AppearanceSettings' shadow range; 0 draws no shadow. */
    suspend fun setShadow(dp: Int)

    /** The offsets, blur and colour of the shadow, each held to its range (see ShadowStyle.coerced). */
    suspend fun setShadowStyle(style: ShadowStyle)

    suspend fun setSavedPresets(presets: List<SavedPreset>)

    /** The size in sp of one type role, clamped to TextSizes' range. */
    suspend fun setTextSize(role: TextRole, sp: Int)

    suspend fun setAccentMode(mode: AccentMode)

    /** A 0xRRGGBB colour (alpha is dropped); null clears it. */
    suspend fun setAccentColor(color: Int?)

    /** Only SyncWidgetAccentUseCase writes this. */
    suspend fun setWidgetAccent(accent: WidgetAccent)
}
