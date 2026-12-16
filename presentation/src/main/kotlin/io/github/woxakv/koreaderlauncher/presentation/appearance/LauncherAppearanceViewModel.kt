package io.github.woxakv.koreaderlauncher.presentation.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundImageStore
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.filesOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import io.github.woxakv.koreaderlauncher.presentation.settings.SystemAccentSource
import java.io.File
import javax.inject.Inject

/**
 * The appearance to draw with. [fontFiles] are the Custom fonts on this device by id; [backgroundFile] the background picture's, or null for none.
 */
data class LauncherAppearance(
    val settings: AppearanceSettings,
    val fontFiles: Map<String, File>,
    val backgroundFile: File? = null,
)

/** Feeds [LauncherTheme]: the stored appearance settings, read for the whole activity. */
@HiltViewModel
class LauncherAppearanceViewModel @Inject constructor(
    appearanceSettings: AppearanceSettingsRepository,
    fonts: CustomFontStore,
    images: BackgroundImageStore,
    /** Where [LauncherTheme] reads the System accent colour. */
    val systemAccent: SystemAccentSource,
) : ViewModel() {

    /** Null until the settings have been read, so the first frame isn't drawn in the wrong theme. */
    val appearance: StateFlow<LauncherAppearance?> = appearanceSettings.appearance
        .map { settings ->
            LauncherAppearance(
                settings,
                fontFiles = fonts.filesOf(settings.fonts),
                backgroundFile = settings.backgroundImage?.let { images.file(it) },
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
