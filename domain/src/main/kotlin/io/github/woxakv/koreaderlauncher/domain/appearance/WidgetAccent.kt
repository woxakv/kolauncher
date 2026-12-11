package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlinx.coroutines.flow.first

/**
 * The Accent as the Reading widgets draw it, resolved ahead of time because a widget cannot read
 * Compose's dynamic colour. One 0xRRGGBB colour per theme (the System colour differs between
 * Light and Dark, and a widget following the system theme needs both), or null for no accent.
 * Stored with the appearance settings; the app refreshes it whenever it opens or the Accent changes.
 */
data class WidgetAccent(val light: Int?, val dark: Int?) {
    fun forTheme(dark: Boolean): Int? = if (dark) this.dark else light

    companion object {
        val NONE = WidgetAccent(null, null)

        /** Widgets draw marks, so each theme's colour is resolved for [AccentUse.MARK]. */
        fun resolve(
            mode: AccentMode,
            systemLight: Int?,
            systemDark: Int?,
            custom: Int?,
            dynamicColorAvailable: Boolean,
        ): WidgetAccent {
            fun colour(dark: Boolean, system: Int?): Int? = when (
                val resolved = AccentResolver.resolve(mode, system, custom, dark, dynamicColorAvailable, AccentUse.MARK)
            ) {
                is ResolvedAccent.Colour -> resolved.color
                ResolvedAccent.None -> null
            }
            return WidgetAccent(colour(dark = false, systemLight), colour(dark = true, systemDark))
        }
    }
}

/**
 * Resolves the stored Accent setting for the widgets and stores the result. Returns whether it
 * differs from what was stored, which is when the Reading widgets need a redraw.
 */
class SyncWidgetAccentUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(systemLight: Int?, systemDark: Int?, dynamicColorAvailable: Boolean): Boolean {
        val current = settings.appearance.first()
        val resolved = WidgetAccent.resolve(
            current.accentMode, systemLight, systemDark, current.accentColor, dynamicColorAvailable,
        )
        if (resolved == current.widgetAccent) return false
        settings.setWidgetAccent(resolved)
        return true
    }
}
