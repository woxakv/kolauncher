package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.ResolvedAccent
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentColorUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentModeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the System accent comes from: the device's Material You colour, where it exists (Android 12+). */
interface SystemAccentSource {
    val available: Boolean

    /** The 0xRRGGBB `primary` of the system's dynamic colour scheme, or null when not [available]. */
    fun systemColor(dark: Boolean): Int?
}

/** One of the eight curated Custom colours. [color] is as stored; [shown] is after the contrast adjustment. */
data class AccentSwatch(val name: String, val color: Int, val shown: Int, val selected: Boolean)

/**
 * What the Accent section draws. [systemPreview] and [customPreview] are the adjusted colours the
 * theme would use right now, or null (System unavailable, no Custom colour yet).
 */
data class AccentState(
    val mode: AccentMode = AccentMode.OFF,
    val modes: List<AccentMode> = listOf(AccentMode.OFF, AccentMode.CUSTOM),
    val systemPreview: Int? = null,
    val swatches: List<AccentSwatch> = emptyList(),
    val customPreview: Int? = null,
    /** The stored Custom colour as 0xRRGGBB, or null until one is chosen. */
    val customColour: Int? = null,
)

/** The eight swatches: picked to read on Kaleido and phones; the resolver still adjusts each per theme. */
internal val AccentSwatchColors: List<Pair<String, Int>> = listOf(
    "Blue" to 0x1565C0,
    "Teal" to 0x00796B,
    "Green" to 0x2E7D32,
    "Olive" to 0x6B7300,
    "Orange" to 0xC24E00,
    "Red" to 0xC62828,
    "Magenta" to 0xAD1457,
    "Purple" to 0x6A1B9A,
)

/** The Accent section of Settings > Appearance: the mode and the Custom colour picked in the colour picker. */
@HiltViewModel
class AccentSettingsViewModel @Inject constructor(
    private val appearanceSettings: AppearanceSettingsRepository,
    private val setAccentMode: SetAccentModeUseCase,
    private val setAccentColor: SetAccentColorUseCase,
    private val system: SystemAccentSource,
) : ViewModel() {

    private val dark = MutableStateFlow(false)

    val state: StateFlow<AccentState> = combine(appearanceSettings.appearance, dark) { settings, dark ->
        val colour = settings.accentColor
        fun adjusted(color: Int?, systemColor: Boolean): Int? = when (
            val r = AccentResolver.resolve(
                if (systemColor) AccentMode.SYSTEM else AccentMode.CUSTOM,
                systemColor = color, customColor = color, dark = dark, dynamicColorAvailable = system.available,
                paper = settings.paper(dark), ink = settings.ink(dark),
            )
        ) {
            is ResolvedAccent.Colour -> r.color
            ResolvedAccent.None -> null
        }
        AccentState(
            mode = settings.accentMode,
            modes = AccentMode.entries.filter { AccentResolver.isAvailable(it, system.available) },
            systemPreview = if (system.available) adjusted(system.systemColor(dark), systemColor = true) else null,
            swatches = AccentSwatchColors.map { (name, color) ->
                AccentSwatch(name, color, adjusted(color, false)!!, selected = colour == color)
            },
            customPreview = colour?.let { adjusted(it, false) },
            customColour = settings.accentColor,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccentState())

    /** The theme in effect (Light or Dark), since the shown colours are adjusted for it. */
    fun onDarkThemeChanged(isDark: Boolean) {
        dark.value = isDark
    }

    fun onModeSelected(mode: AccentMode) {
        if (!AccentResolver.isAvailable(mode, system.available)) return
        viewModelScope.launch {
            if (mode == AccentMode.CUSTOM && appearanceSettings.appearance.first().accentColor == null) setAccentColor(AccentSwatchColors.first().second)
            setAccentMode(mode)
        }
    }

    /** Stores the colour chosen in the colour picker (a swatch, the wheel or a hex). */
    fun onColourChosen(color: Int) {
        viewModelScope.launch { setAccentColor(color) }
    }
}
