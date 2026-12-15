package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.ui.graphics.Color
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoColors
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings

/**
 * The custom Paper and Ink the Reading widgets, their bitmaps and the in-app Stats bitmaps draw
 * with. The drawing code takes only `dark: Boolean`, so whoever is about to draw (a widget's
 * appearance flow, the theme) calls [update] first; [colours] then gives that theme's grays.
 * Unset colours leave the white and black defaults.
 */
object WidgetPaperInk {
    private class Pairs(
        val lightPaper: Int?,
        val lightInk: Int?,
        val darkPaper: Int?,
        val darkInk: Int?,
        val readingTextSize: String,
        val customFontName: String?,
    )

    @Volatile
    private var current = Pairs(null, null, null, null, AppearanceSettings().readingTextSize.name, null)

    fun update(settings: AppearanceSettings) {
        current = Pairs(
            settings.lightPaper,
            settings.lightInk,
            settings.darkPaper,
            settings.darkInk,
            settings.readingTextSize.name,
            settings.customFontName,
        )
    }

    /** The Custom font's name, or null when the widgets keep the system font. */
    val customFontName: String?
        get() = current.customFontName

    /**
     * Changes whenever the Paper, the Ink or the Reading text size does; part of the widgets' signatures, so a
     * widget that skips an unchanged picture redraws when the text size changes too.
     */
    val signature: String
        get() = current.let { "${it.lightPaper}/${it.lightInk}/${it.darkPaper}/${it.darkInk}/${it.readingTextSize}/${it.customFontName}" }

    /** The same text for [settings], without applying it. */
    fun signatureOf(settings: AppearanceSettings): String =
        "${settings.lightPaper}/${settings.lightInk}/${settings.darkPaper}/${settings.darkInk}/${settings.readingTextSize.name}/${settings.customFontName}"

    fun colours(dark: Boolean): KoColors {
        val base = if (dark) KoColors.Dark else KoColors.Light
        val pairs = current
        val paper = if (dark) pairs.darkPaper else pairs.lightPaper
        val ink = if (dark) pairs.darkInk else pairs.lightInk
        if (paper == null && ink == null) return base
        return KoColors.derive(
            paper?.let { Color(AccentResolver.opaque(it)) } ?: base.paper,
            ink?.let { Color(AccentResolver.opaque(it)) } ?: base.ink,
        )
    }
}
