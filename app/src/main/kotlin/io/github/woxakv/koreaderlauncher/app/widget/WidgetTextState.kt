package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.data.repository.decodeFontRef
import io.github.woxakv.koreaderlauncher.data.repository.encodeFontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_EXTERNAL_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_FONT_KEY_PREFIX
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_GAP_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_SPACING_FOLLOWS_GLOBAL
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides

/* A widget's Advanced Appearance, kept in its Glance state under the same keys for every kind. */

private fun fontKey(role: TextRole) = stringPreferencesKey("$WIDGET_FONT_KEY_PREFIX${role.name.lowercase()}")
private fun sizeKey(role: TextRole) = intPreferencesKey("look_size_${role.name.lowercase()}_sp")

internal fun Preferences.toTextOverrides() = WidgetTextOverrides(
    fonts = TextRole.entries.mapNotNull { role -> this[fontKey(role)]?.let { role to decodeFontRef(it) } }.toMap(),
    sizes = TextRole.entries.mapNotNull { role -> this[sizeKey(role)]?.let { role to it } }.toMap(),
)

internal fun MutablePreferences.putTextOverrides(overrides: WidgetTextOverrides) {
    TextRole.entries.forEach { role ->
        val font = overrides.fonts[role]
        if (font == null) remove(fontKey(role)) else this[fontKey(role)] = encodeFontRef(font)
        val size = overrides.sizes[role]
        if (size == null) remove(sizeKey(role)) else this[sizeKey(role)] = size
    }
}

private val externalKey = intPreferencesKey(WIDGET_EXTERNAL_KEY)
private val gapKey = intPreferencesKey(WIDGET_GAP_KEY)

/** The spacing a placed widget sets for itself; a value left out, or [WIDGET_SPACING_FOLLOWS_GLOBAL], follows the global one. */
internal fun Preferences.toWidgetSpacing() = WidgetSpacing(
    externalDp = this[externalKey]?.takeIf { it != WIDGET_SPACING_FOLLOWS_GLOBAL },
    gapDp = this[gapKey]?.takeIf { it != WIDGET_SPACING_FOLLOWS_GLOBAL },
)
