package io.github.woxakv.koreaderlauncher.presentation.appearance

import androidx.compose.ui.graphics.Color
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoAccent
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ResolvedAccent
import io.github.woxakv.koreaderlauncher.presentation.settings.SystemAccentSource

/**
 * The Accent the theme draws, or null when it is Off (or System where unavailable). Depends on the
 * resolved theme only, never on the E-ink preset.
 */
internal fun themeAccent(settings: AppearanceSettings, dark: Boolean, system: SystemAccentSource): KoAccent? {
    val resolved = AccentResolver.resolve(
        mode = settings.accentMode,
        systemColor = if (system.available) system.systemColor(dark) else null,
        customColor = settings.accentColor,
        dark = dark,
        dynamicColorAvailable = system.available,
        paper = settings.paper(dark),
        ink = settings.ink(dark),
    )
    return (resolved as? ResolvedAccent.Colour)?.let { KoAccent(Color(AccentResolver.opaque(it.color)), Color(AccentResolver.opaque(it.onAccent))) }
}
