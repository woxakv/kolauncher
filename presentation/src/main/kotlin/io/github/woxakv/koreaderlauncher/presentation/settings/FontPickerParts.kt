package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings

/**
 * MIME types for the file picker. Font types are registered inconsistently across file managers, so
 * octet-stream is included; the picked file is checked anyway.
 */
internal val FONT_MIME_TYPES = arrayOf(
    "font/ttf",
    "font/otf",
    "application/x-font-ttf",
    "application/x-font-opentype",
    "application/vnd.ms-opentype",
    "application/octet-stream",
)

/** What a font reference is called on screen. */
internal fun FontSettings.label(font: FontRef, systemName: String): String =
    (font as? FontRef.Added)?.let { added -> fonts.firstOrNull { it.id == added.id }?.name } ?: systemName

/** The system font, then every added one. */
internal fun FontSettings.choices(): List<FontRef> = listOf(FontRef.System) + fonts.map { FontRef.Added(it.id) }
