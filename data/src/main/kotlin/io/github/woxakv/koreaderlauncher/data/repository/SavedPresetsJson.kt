package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceLook
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** A saved preset as stored, in DataStore and in a Backup. Colours are 0xRRGGBB; absent means default. */
@Serializable
data class SavedPresetDto(
    val id: String,
    val name: String,
    val lightPaper: Int? = null,
    val lightInk: Int? = null,
    val darkPaper: Int? = null,
    val darkInk: Int? = null,
    val lightCardFill: Int? = null,
    val darkCardFill: Int? = null,
    val cornerRadiusDp: Int = AppearanceSettings.DEFAULT_CORNER_RADIUS,
    val borderWidthDp: Int = AppearanceSettings.DEFAULT_BORDER_WIDTH,
    val shadowDp: Int = AppearanceSettings.DEFAULT_SHADOW,
    val accentMode: String = AccentMode.OFF.name,
    val accentColor: Int? = null,
)

private val json = Json { ignoreUnknownKeys = true }

fun SavedPreset.toDto() = SavedPresetDto(
    id, name, look.lightPaper, look.lightInk, look.darkPaper, look.darkInk,
    look.lightCardFill, look.darkCardFill, look.cornerRadiusDp, look.borderWidthDp, look.shadowDp,
    look.accentMode.name, look.accentColor,
)

fun SavedPresetDto.toDomain() = SavedPreset(
    id, name,
    AppearanceLook(
        lightPaper, lightInk, darkPaper, darkInk, lightCardFill, darkCardFill,
        AppearanceSettings.coerceCornerRadius(cornerRadiusDp),
        AppearanceSettings.coerceBorderWidth(borderWidthDp),
        AppearanceSettings.coerceShadow(shadowDp),
        AccentMode.entries.firstOrNull { it.name == accentMode } ?: AccentMode.OFF,
        accentColor,
    ),
)

fun encodeSavedPresets(presets: List<SavedPreset>): String =
    json.encodeToString(ListSerializer(SavedPresetDto.serializer()), presets.map { it.toDto() })

/** Unreadable or missing text gives no presets. */
fun decodeSavedPresets(text: String?): List<SavedPreset> =
    if (text.isNullOrEmpty()) emptyList()
    else runCatching { json.decodeFromString(ListSerializer(SavedPresetDto.serializer()), text).map { it.toDomain() } }
        .getOrDefault(emptyList())
