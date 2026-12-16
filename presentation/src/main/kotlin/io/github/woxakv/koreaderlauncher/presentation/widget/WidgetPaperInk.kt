package io.github.woxakv.koreaderlauncher.presentation.widget

import java.util.Locale
import androidx.compose.ui.graphics.Color
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoColors
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings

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
        val fonts: String,
    )

    @Volatile
    private var current = Pairs(null, null, null, null, AppearanceSettings().readingTextSize.name, FontSettings().toString())

    fun update(settings: AppearanceSettings) {
        current = Pairs(
            settings.lightPaper,
            settings.lightInk,
            settings.darkPaper,
            settings.darkInk,
            settings.readingTextSize.name,
            settings.fonts.toString(),
        )
    }

    /**
     * Changes whenever the Paper, the Ink or the Reading text size does; part of the widgets' signatures, so a
     * widget that skips an unchanged picture redraws when the text size changes too. The App language is
     * in it for the same reason.
     */
    val signature: String
        get() = current.let { "${it.lightPaper}/${it.lightInk}/${it.darkPaper}/${it.darkInk}/${it.readingTextSize}/${it.fonts}/${language()}" }

    /** The same text for [settings], without applying it. */
    fun signatureOf(settings: AppearanceSettings): String =
        "${settings.lightPaper}/${settings.lightInk}/${settings.darkPaper}/${settings.darkInk}/${settings.readingTextSize.name}/${settings.fonts}/${language()}"

    private fun language() = Locale.getDefault().toLanguageTag()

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
