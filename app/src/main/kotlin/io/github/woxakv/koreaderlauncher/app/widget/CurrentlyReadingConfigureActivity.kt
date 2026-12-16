package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.CurrentlyReadingSettings
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentlyReadingSettingsScreen
import javax.inject.Inject

/** A Currently Reading widget's settings screen. */
@AndroidEntryPoint
class CurrentlyReadingConfigureActivity : LibraryWidgetConfigureActivity<CurrentlyReadingSettings>() {
    override val kind = ReadingWidgetKind.CURRENTLY_READING

    @Inject
    lateinit var getCurrentBook: GetCurrentBookUseCase

    // It shows no Library, so adding it starts no scan.
    override val scansLibrary = false

    override fun read(state: Preferences) = state.toCurrentlyReadingSettings()

    override fun write(state: MutablePreferences, settings: CurrentlyReadingSettings) =
        state.putCurrentlyReadingSettings(settings)

    override suspend fun redraw(glanceId: GlanceId) =
        CurrentlyReadingGlanceWidget(getCurrentBook).update(this, glanceId)

    @Composable
    override fun SettingsScreen(
        settings: CurrentlyReadingSettings,
        names: LibraryNames,
        onChange: (CurrentlyReadingSettings) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    ) = CurrentlyReadingSettingsScreen(settings, onChange, onSave, onCancel)
}
