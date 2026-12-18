package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment

/** Light, Dark, or whatever the system is set to. Both palettes are black and white only. */
enum class ThemeMode { LIGHT, DARK, FOLLOW_SYSTEM }

/**
 * How the whole launcher looks: Pages, drawer, Settings, Stats and Vocabulary. Each field is
 * stored on its own in AppearanceSettingsRepository; the E-ink preset writes several of them.
 *
 * [homeBackgroundOpacity] and [drawerBackgroundOpacity] are percentages: 0 shows the wallpaper
 * fully, 100 hides it behind a solid background. Settings, Stats, Vocabulary and the other
 * in-app screens are always solid and have no opacity setting. [fonts] holds the Custom fonts and which Type
 * role uses which. [labelAlignment] lines up app labels in the drawer and app pickers.
 */
data class AppearanceSettings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val homeBackgroundOpacity: Int = MAX_OPACITY,
    val drawerBackgroundOpacity: Int = MAX_OPACITY,
    val fonts: FontSettings = FontSettings(),
    val drawerText: DrawerText = DrawerText(),
    val boldText: Boolean = false,
    val textScale: Float = DEFAULT_TEXT_SCALE,
    val labelAlignment: HorizontalAlignment = HorizontalAlignment.START,
    val reduceAnimations: Boolean = false,
    /**
     * Whether a swipe between Pages slides. Independent of [reduceAnimations]: it plays even when
     * that is on, which leaves every other animation off.
     */
    val slideBetweenPages: Boolean = false,
    /** The text size of the Reading widgets, on its own scale (see [ReadingTextSize]). */
    val readingTextSize: ReadingTextSize = ReadingTextSize.MEDIUM,
    /**
     * The optional Paper (background) and Ink (text) of each theme as 0xRRGGBB, or null for the
     * default white and black. The Grays are derived from them.
     */
    val lightPaper: Int? = null,
    val lightInk: Int? = null,
    val darkPaper: Int? = null,
    val darkInk: Int? = null,
    /** The optional Card fill of each theme (Sections, dialogs, menus) as 0xRRGGBB; null means Paper. */
    val lightCardFill: Int? = null,
    val darkCardFill: Int? = null,
    /** The Design tokens: corner radius and border width in dp, within their ranges. */
    val cornerRadiusDp: Int = DEFAULT_CORNER_RADIUS,
    val borderWidthDp: Int = DEFAULT_BORDER_WIDTH,
    /** The drop shadow under cards in dp; 0 draws none. */
    val shadowDp: Int = DEFAULT_SHADOW,
    /** How that shadow is drawn; the default is the soft shadow. */
    val shadowStyle: ShadowStyle = ShadowStyle(),
    /** Looks the user saved under a name, in the order saved. */
    val savedPresets: List<SavedPreset> = emptyList(),
    /** The size of each type role in sp, on top of [textScale]. */
    val textSizes: TextSizes = TextSizes(),
    /**
     * The current Background picture: the stored file drawn behind every screen in place of the system
     * wallpaper, or null. The two opacities cover it the same way.
     */
    val backgroundImage: String? = null,
    /** Every Background picture the user added, in the order added. [backgroundImage] is one of them. */
    val backgroundImages: List<String> = emptyList(),
    /** Moves [backgroundImage] on through [backgroundImages] after a set time. Off by default. */
    val backgroundRotation: BackgroundRotation = BackgroundRotation(),
    /** Off by default. See AccentResolver for how the mode and colour become a drawn colour. */
    val accentMode: AccentMode = AccentMode.OFF,
    /** The picked colour as 0xRRGGBB, used when [accentMode] is Custom; null until one is picked. */
    val accentColor: Int? = null,
    /**
     * The Accent resolved for the Reading widgets (see [WidgetAccent]); derived, so a Backup does
     * not hold it and only SyncWidgetAccentUseCase writes it.
     */
    val widgetAccent: WidgetAccent = WidgetAccent.NONE,
) {
    /** The custom Paper of the Light or Dark theme, or null. */
    fun paper(dark: Boolean): Int? = if (dark) darkPaper else lightPaper

    /** The custom Card fill of the Light or Dark theme, or null for Paper. */
    fun cardFill(dark: Boolean): Int? = if (dark) darkCardFill else lightCardFill

    /** The custom Ink of the Light or Dark theme, or null. */
    fun ink(dark: Boolean): Int? = if (dark) darkInk else lightInk

    companion object {
        const val MIN_CORNER_RADIUS = 0
        const val MAX_CORNER_RADIUS = 24
        const val DEFAULT_CORNER_RADIUS = 8
        const val MIN_BORDER_WIDTH = 0
        const val MAX_BORDER_WIDTH = 4
        const val DEFAULT_BORDER_WIDTH = 1
        const val MIN_SHADOW = 0
        const val MAX_SHADOW = 8
        const val DEFAULT_SHADOW = 0

        fun coerceShadow(dp: Int): Int = dp.coerceIn(MIN_SHADOW, MAX_SHADOW)

        fun coerceCornerRadius(dp: Int): Int = dp.coerceIn(MIN_CORNER_RADIUS, MAX_CORNER_RADIUS)

        fun coerceBorderWidth(dp: Int): Int = dp.coerceIn(MIN_BORDER_WIDTH, MAX_BORDER_WIDTH)

        const val MIN_OPACITY = 0
        const val MAX_OPACITY = 100
        const val OPACITY_STEP = 10

        const val MIN_TEXT_SCALE = 0.8f
        const val MAX_TEXT_SCALE = 1.6f
        const val DEFAULT_TEXT_SCALE = 1f
        const val TEXT_SCALE_STEP = 0.1f

        fun coerceOpacity(percent: Int): Int = percent.coerceIn(MIN_OPACITY, MAX_OPACITY)

        /** Clamps to range and rounds to one decimal, so repeated steps don't drift. */
        fun coerceTextScale(scale: Float): Float =
            (Math.round(scale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE) * 10) / 10f)
    }
}
