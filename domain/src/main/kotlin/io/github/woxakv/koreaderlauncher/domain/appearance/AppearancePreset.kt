package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlinx.coroutines.flow.first

/**
 * The part of the Appearance a preset owns: both themes' Paper, Ink and Card fill, the corner
 * radius, border width and shadow, and the Accent. Null Paper, Ink or Card fill mean the defaults.
 */
data class AppearanceLook(
    val lightPaper: Int? = null,
    val lightInk: Int? = null,
    val darkPaper: Int? = null,
    val darkInk: Int? = null,
    val lightCardFill: Int? = null,
    val darkCardFill: Int? = null,
    val cornerRadiusDp: Int = AppearanceSettings.DEFAULT_CORNER_RADIUS,
    val borderWidthDp: Int = AppearanceSettings.DEFAULT_BORDER_WIDTH,
    val shadowDp: Int = AppearanceSettings.DEFAULT_SHADOW,
    val shadowStyle: ShadowStyle = ShadowStyle(),
    val accentMode: AccentMode = AccentMode.OFF,
    val accentColor: Int? = null,
)

/** The look the user has right now. */
fun AppearanceSettings.look() = AppearanceLook(
    lightPaper, lightInk, darkPaper, darkInk, lightCardFill, darkCardFill,
    cornerRadiusDp, borderWidthDp, shadowDp, shadowStyle, accentMode, accentColor,
)

/**
 * A ready-made look. Applying one writes its [look] once, like the E-ink preset, and every value
 * stays editable. It never touches the theme, text, font, backgrounds, bold or animations.
 */
enum class AppearancePreset(val label: String, val summary: String, val look: AppearanceLook) {
    EINK(
        "E-ink",
        "Black on white, hairline borders, no colour",
        AppearanceLook(cornerRadiusDp = 12),
    ),
    EINK_COLOUR(
        "E-ink colour",
        "As E-ink, with a small blue accent",
        AppearanceLook(cornerRadiusDp = 12, accentMode = AccentMode.CUSTOM, accentColor = 0x2B5C9E),
    ),
    SOFT(
        "Soft",
        "Warm tinted cards, no borders, for phones",
        AppearanceLook(
            lightPaper = 0xF6EFE4, lightInk = 0x2B2622, lightCardFill = 0xEBE2D3,
            darkPaper = 0x1B1A19, darkInk = 0xECE6DC, darkCardFill = 0x2A2826,
            cornerRadiusDp = 16, borderWidthDp = 0, shadowDp = 4, accentMode = AccentMode.SYSTEM,
        ),
    ),
    ;

    companion object {
        /** The preset whose look the settings still match exactly, or null for a custom look. */
        fun matching(settings: AppearanceSettings): AppearancePreset? =
            entries.firstOrNull { it.look == settings.look() }
    }
}

/** A look the user saved under [name]. */
data class SavedPreset(val id: String, val name: String, val look: AppearanceLook)

/** The saved preset whose look the settings still match, or null. */
fun AppearanceSettings.matchingSaved(): SavedPreset? = savedPresets.firstOrNull { it.look == look() }

/** Saves the current look under [name]; a saved preset of the same name (any case) is replaced. */
class SaveCurrentLookUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(name: String) {
        val current = settings.appearance.first()
        val clean = name.trim().ifEmpty { "My look" }.take(MAX_NAME)
        val kept = current.savedPresets.filterNot { it.name.equals(clean, ignoreCase = true) }
        settings.setSavedPresets(kept + SavedPreset(java.util.UUID.randomUUID().toString(), clean, current.look()))
    }

    companion object {
        const val MAX_NAME = 24
    }
}

class DeleteSavedPresetUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(id: String) {
        settings.setSavedPresets(settings.appearance.first().savedPresets.filterNot { it.id == id })
    }
}

/** Writes a look through the same setters as Settings. */
class ApplyAppearanceLookUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(look: AppearanceLook) {
        settings.setPaper(false, look.lightPaper)
        settings.setInk(false, look.lightInk)
        settings.setPaper(true, look.darkPaper)
        settings.setInk(true, look.darkInk)
        settings.setCardFill(false, look.lightCardFill)
        settings.setCardFill(true, look.darkCardFill)
        settings.setCornerRadius(look.cornerRadiusDp)
        settings.setBorderWidth(look.borderWidthDp)
        settings.setShadow(look.shadowDp)
        settings.setShadowStyle(look.shadowStyle)
        settings.setAccentMode(look.accentMode)
        settings.setAccentColor(look.accentColor)
    }
}
