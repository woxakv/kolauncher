package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.fontNameOf
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stored in the app's shared DataStore<Preferences>, one key per setting. Enums are stored by name;
 * an unknown name (from a later version) falls back to the default.
 */
@Singleton
class AppearanceSettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : AppearanceSettingsRepository {

    private val themeModeKey = stringPreferencesKey("appearance_theme")
    // The single opacity of earlier versions: still read as the starting value of both new ones.
    private val legacyBackgroundOpacityKey = intPreferencesKey("appearance_background_opacity")
    private val homeBackgroundOpacityKey = intPreferencesKey("appearance_home_background_opacity")
    private val drawerBackgroundOpacityKey = intPreferencesKey("appearance_drawer_background_opacity")
    // The one font of earlier versions, read until the fonts are first written.
    private val legacyFontNameKey = stringPreferencesKey("appearance_custom_font_name")
    private val fontsKey = stringPreferencesKey("appearance_fonts")
    private val backgroundImageKey = stringPreferencesKey("appearance_background_image")
    private val backgroundImagesKey = stringPreferencesKey("appearance_background_images")
    private val rotationEnabledKey = booleanPreferencesKey("appearance_rotation_enabled")
    private val rotationHoursKey = doublePreferencesKey("appearance_rotation_hours")
    private val rotationOrderKey = stringPreferencesKey("appearance_rotation_order")
    private val rotationLastChangeKey = longPreferencesKey("appearance_rotation_last_change")
    private val rotationShownKey = stringPreferencesKey("appearance_rotation_shown")
    private val boldTextKey = booleanPreferencesKey("appearance_bold_text")
    private val textScaleKey = floatPreferencesKey("appearance_text_scale")
    private val labelAlignmentKey = stringPreferencesKey("appearance_label_alignment")
    private val drawerFontKey = stringPreferencesKey("appearance_drawer_font")
    private val drawerTextSizeKey = intPreferencesKey("appearance_drawer_text_size_sp")
    private val reduceAnimationsKey = booleanPreferencesKey("appearance_reduce_animations")
    private val slideBetweenPagesKey = booleanPreferencesKey("appearance_slide_between_pages")
    private val readingTextSizeKey = stringPreferencesKey("appearance_reading_text_size")
    private fun textSizeKey(role: TextRole) = intPreferencesKey("appearance_text_size_${role.name.lowercase()}_sp")
    private val cornerRadiusKey = intPreferencesKey("appearance_corner_radius_dp")
    private val borderWidthKey = intPreferencesKey("appearance_border_width_dp")
    private val shadowKey = intPreferencesKey("appearance_shadow_dp")
    private val shadowOffsetXKey = intPreferencesKey("appearance_shadow_offset_x_dp")
    private val shadowOffsetYKey = intPreferencesKey("appearance_shadow_offset_y_dp")
    private val shadowBlurKey = intPreferencesKey("appearance_shadow_blur_dp")
    private val shadowColorKey = intPreferencesKey("appearance_shadow_color")
    private val savedPresetsKey = stringPreferencesKey("appearance_saved_presets")
    private val lightPaperKey = intPreferencesKey("appearance_light_paper")
    private val lightInkKey = intPreferencesKey("appearance_light_ink")
    private val darkPaperKey = intPreferencesKey("appearance_dark_paper")
    private val darkInkKey = intPreferencesKey("appearance_dark_ink")
    private val lightCardFillKey = intPreferencesKey("appearance_light_card_fill")
    private val darkCardFillKey = intPreferencesKey("appearance_dark_card_fill")
    private val accentModeKey = stringPreferencesKey("appearance_accent_mode")
    private val accentColorKey = intPreferencesKey("appearance_accent_color")
    private val widgetAccentLightKey = intPreferencesKey("appearance_widget_accent_light")
    private val widgetAccentDarkKey = intPreferencesKey("appearance_widget_accent_dark")

    override val appearance: Flow<AppearanceSettings> = dataStore.data
        .map { prefs ->
            val defaults = AppearanceSettings()
            AppearanceSettings(
                theme = enumOrNull<ThemeMode>(prefs[themeModeKey]) ?: defaults.theme,
                homeBackgroundOpacity = AppearanceSettings.coerceOpacity(
                    prefs[homeBackgroundOpacityKey] ?: prefs[legacyBackgroundOpacityKey]
                        ?: defaults.homeBackgroundOpacity,
                ),
                drawerBackgroundOpacity = AppearanceSettings.coerceOpacity(
                    prefs[drawerBackgroundOpacityKey] ?: prefs[legacyBackgroundOpacityKey]
                        ?: defaults.drawerBackgroundOpacity,
                ),
                fonts = prefs.fonts(),
                backgroundImage = prefs[backgroundImageKey],
                // An install from before several pictures holds only the current one: it is the list.
                backgroundImages = prefs[backgroundImagesKey]?.split('\n')?.filter { it.isNotBlank() }
                    ?: listOfNotNull(prefs[backgroundImageKey]),
                backgroundRotation = BackgroundRotation(
                    enabled = prefs[rotationEnabledKey] ?: false,
                    intervalHours = prefs[rotationHoursKey]?.takeIf(BackgroundRotation::isValidInterval)
                        ?: BackgroundRotation.DEFAULT_HOURS,
                    order = enumOrNull<RotationOrder>(prefs[rotationOrderKey]) ?: RotationOrder.IN_ORDER,
                    lastChangeAt = prefs[rotationLastChangeKey] ?: 0,
                    shown = prefs[rotationShownKey]?.split('\n')?.filter { it.isNotBlank() }.orEmpty(),
                ),
                boldText = prefs[boldTextKey] ?: defaults.boldText,
                textScale = AppearanceSettings.coerceTextScale(prefs[textScaleKey] ?: defaults.textScale),
                drawerText = DrawerText(
                    font = prefs[drawerFontKey]?.let(::decodeFontRef),
                    textSize = prefs[drawerTextSizeKey]?.coerceIn(WidgetTextOverrides.MIN_SP, WidgetTextOverrides.MAX_SP),
                ),
                labelAlignment = enumOrNull<HorizontalAlignment>(prefs[labelAlignmentKey])
                    ?: defaults.labelAlignment,
                reduceAnimations = prefs[reduceAnimationsKey] ?: defaults.reduceAnimations,
                slideBetweenPages = prefs[slideBetweenPagesKey] ?: defaults.slideBetweenPages,
                readingTextSize = enumOrNull<ReadingTextSize>(prefs[readingTextSizeKey]) ?: defaults.readingTextSize,
                lightPaper = prefs[lightPaperKey],
                lightInk = prefs[lightInkKey],
                darkPaper = prefs[darkPaperKey],
                darkInk = prefs[darkInkKey],
                lightCardFill = prefs[lightCardFillKey],
                darkCardFill = prefs[darkCardFillKey],
                textSizes = TextRole.entries.fold(TextSizes()) { sizes, role ->
                    sizes.with(role, prefs[textSizeKey(role)] ?: role.defaultSp)
                },
                cornerRadiusDp = AppearanceSettings.coerceCornerRadius(prefs[cornerRadiusKey] ?: defaults.cornerRadiusDp),
                borderWidthDp = AppearanceSettings.coerceBorderWidth(prefs[borderWidthKey] ?: defaults.borderWidthDp),
                shadowDp = AppearanceSettings.coerceShadow(prefs[shadowKey] ?: defaults.shadowDp),
                shadowStyle = ShadowStyle(
                    prefs[shadowOffsetXKey] ?: 0,
                    prefs[shadowOffsetYKey] ?: 0,
                    prefs[shadowBlurKey],
                    prefs[shadowColorKey],
                ).coerced(),
                savedPresets = decodeSavedPresets(prefs[savedPresetsKey]),
                accentMode = enumOrNull<AccentMode>(prefs[accentModeKey]) ?: defaults.accentMode,
                accentColor = prefs[accentColorKey],
                widgetAccent = WidgetAccent(prefs[widgetAccentLightKey], prefs[widgetAccentDarkKey]),
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeModeKey] = mode.name }
    }

    override suspend fun setHomeBackgroundOpacity(percent: Int) {
        dataStore.edit { it[homeBackgroundOpacityKey] = AppearanceSettings.coerceOpacity(percent) }
    }

    override suspend fun setDrawerBackgroundOpacity(percent: Int) {
        dataStore.edit { it[drawerBackgroundOpacityKey] = AppearanceSettings.coerceOpacity(percent) }
    }

    override suspend fun updateFonts(change: (FontSettings) -> FontSettings) {
        dataStore.edit { it[fontsKey] = encodeFontSettings(change(it.fonts())) }
    }

    private fun Preferences.fonts(): FontSettings =
        this[fontsKey]?.let(::decodeFontSettings) ?: this[legacyFontNameKey]?.let {
            FontSettings(
                fonts = listOf(CustomFont(CustomFontStore.LEGACY_ID, fontNameOf(it))),
                default = FontRef.Added(CustomFontStore.LEGACY_ID),
            )
        } ?: FontSettings()

    override suspend fun setBackgroundImages(names: List<String>) {
        dataStore.edit { it[backgroundImagesKey] = names.joinToString("\n") }
    }

    override suspend fun setBackgroundRotation(rotation: BackgroundRotation) {
        dataStore.edit {
            it[rotationEnabledKey] = rotation.enabled
            it[rotationHoursKey] = rotation.intervalHours
            it[rotationOrderKey] = rotation.order.name
            it[rotationLastChangeKey] = rotation.lastChangeAt
            it[rotationShownKey] = rotation.shown.joinToString("\n")
        }
    }

    override suspend fun setBackgroundImage(name: String?) {
        dataStore.edit { if (name == null) it.remove(backgroundImageKey) else it[backgroundImageKey] = name }
    }

    override suspend fun setBoldText(enabled: Boolean) {
        dataStore.edit { it[boldTextKey] = enabled }
    }

    override suspend fun setTextScale(scale: Float) {
        dataStore.edit { it[textScaleKey] = AppearanceSettings.coerceTextScale(scale) }
    }

    override suspend fun setLabelAlignment(alignment: HorizontalAlignment) {
        dataStore.edit { it[labelAlignmentKey] = alignment.name }
    }

    override suspend fun setDrawerText(text: DrawerText) {
        dataStore.edit {
            it.setOrRemove(drawerTextSizeKey, text.textSize)
            val font = text.font?.let(::encodeFontRef)
            if (font == null) it.remove(drawerFontKey) else it[drawerFontKey] = font
        }
    }

    override suspend fun setReduceAnimations(enabled: Boolean) {
        dataStore.edit { it[reduceAnimationsKey] = enabled }
    }

    override suspend fun setTextSize(role: TextRole, sp: Int) {
        dataStore.edit { it[textSizeKey(role)] = TextSizes().with(role, sp)[role] }
    }

    override suspend fun setCornerRadius(dp: Int) {
        dataStore.edit { it[cornerRadiusKey] = AppearanceSettings.coerceCornerRadius(dp) }
    }

    override suspend fun setBorderWidth(dp: Int) {
        dataStore.edit { it[borderWidthKey] = AppearanceSettings.coerceBorderWidth(dp) }
    }

    override suspend fun setShadow(dp: Int) {
        dataStore.edit { it[shadowKey] = AppearanceSettings.coerceShadow(dp) }
    }

    override suspend fun setShadowStyle(style: ShadowStyle) {
        val clean = style.coerced()
        dataStore.edit {
            it[shadowOffsetXKey] = clean.offsetXDp
            it[shadowOffsetYKey] = clean.offsetYDp
            clean.blurDp?.let { blur -> it[shadowBlurKey] = blur } ?: it.remove(shadowBlurKey)
            clean.color?.let { colour -> it[shadowColorKey] = colour } ?: it.remove(shadowColorKey)
        }
    }

    override suspend fun setSavedPresets(presets: List<SavedPreset>) {
        dataStore.edit { it[savedPresetsKey] = encodeSavedPresets(presets) }
    }

    override suspend fun setPaper(dark: Boolean, color: Int?) {
        dataStore.edit { it.setColour(if (dark) darkPaperKey else lightPaperKey, color) }
    }

    override suspend fun setCardFill(dark: Boolean, color: Int?) {
        dataStore.edit { it.setColour(if (dark) darkCardFillKey else lightCardFillKey, color) }
    }

    override suspend fun setInk(dark: Boolean, color: Int?) {
        dataStore.edit { it.setColour(if (dark) darkInkKey else lightInkKey, color) }
    }

    private fun MutablePreferences.setColour(key: Preferences.Key<Int>, color: Int?) {
        if (color == null) remove(key) else this[key] = color and 0xFFFFFF
    }

    override suspend fun setReadingTextSize(size: ReadingTextSize) {
        dataStore.edit { it[readingTextSizeKey] = size.name }
    }

    override suspend fun setSlideBetweenPages(enabled: Boolean) {
        dataStore.edit { it[slideBetweenPagesKey] = enabled }
    }

    override suspend fun setAccentMode(mode: AccentMode) {
        dataStore.edit { it[accentModeKey] = mode.name }
    }

    override suspend fun setAccentColor(color: Int?) {
        dataStore.edit { if (color == null) it.remove(accentColorKey) else it[accentColorKey] = color and 0xFFFFFF }
    }

    override suspend fun setWidgetAccent(accent: WidgetAccent) {
        dataStore.edit {
            it.setOrRemove(widgetAccentLightKey, accent.light?.and(0xFFFFFF))
            it.setOrRemove(widgetAccentDarkKey, accent.dark?.and(0xFFFFFF))
        }
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: androidx.datastore.preferences.core.Preferences.Key<Int>,
        value: Int?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        name?.let { stored -> enumValues<E>().firstOrNull { it.name == stored } }
}
