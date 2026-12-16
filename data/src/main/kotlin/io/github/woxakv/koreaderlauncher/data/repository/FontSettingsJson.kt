package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** How [FontSettings] are stored. A font reference is the font's id, or empty for the system font. */
@Serializable
private data class FontSettingsDto(
    val fonts: List<CustomFontDto> = emptyList(),
    val default: String = "",
    val roles: Map<String, String> = emptyMap(),
)

@Serializable
private data class CustomFontDto(val id: String, val name: String, val revision: Int = 0)

private val fontJson = Json { ignoreUnknownKeys = true }

/** The stored form of one font reference, also used in a widget's state. */
fun encodeFontRef(font: FontRef): String = if (font is FontRef.Added) font.id else ""

fun decodeFontRef(stored: String): FontRef = if (stored.isEmpty()) FontRef.System else FontRef.Added(stored)

internal fun encodeFontSettings(settings: FontSettings): String = fontJson.encodeToString(
    FontSettingsDto.serializer(),
    FontSettingsDto(
        fonts = settings.fonts.map { CustomFontDto(it.id, it.name, it.revision) },
        default = encodeFontRef(settings.default),
        roles = settings.roles.map { (role, font) -> role.name to encodeFontRef(font) }.toMap(),
    ),
)

/** Unreadable text reads as no fonts; a role this version doesn't know is left out. */
internal fun decodeFontSettings(stored: String): FontSettings {
    val dto = runCatching { fontJson.decodeFromString(FontSettingsDto.serializer(), stored) }.getOrNull()
        ?: return FontSettings()
    return FontSettings(
        fonts = dto.fonts.map { CustomFont(it.id, it.name, it.revision) },
        default = decodeFontRef(dto.default),
        roles = dto.roles.mapNotNull { (name, font) ->
            TextRole.entries.firstOrNull { it.name == name }?.let { it to decodeFontRef(font) }
        }.toMap(),
    )
}
