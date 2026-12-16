package io.github.woxakv.koreaderlauncher.presentation.appearance

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole

/** The fonts [LauncherTheme] has loaded, for the Launcher widgets that pick their own. */
class CustomFonts(
    val settings: FontSettings = FontSettings(),
    val families: Map<String, FontFamily> = emptyMap(),
) {
    /**
     * The family a widget's [override] draws [role] in, or null when it has none, so the theme's
     * own font stays.
     */
    fun override(role: TextRole, override: FontRef?): FontFamily? {
        if (override == null) return null
        return settings.resolve(role, families.keys, override)?.let(families::get) ?: FontFamily.Default
    }
}

val LocalCustomFonts = staticCompositionLocalOf { CustomFonts() }
