package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.GetNextInSeriesUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings
import io.github.woxakv.koreaderlauncher.presentation.nextinseries.NextInSeriesSettingsScreen
import javax.inject.Inject

/** A Next in series widget's settings screen. */
@AndroidEntryPoint
class NextInSeriesConfigureActivity : LibraryWidgetConfigureActivity<NextInSeriesSettings>() {
    override val kind = ReadingWidgetKind.NEXT_IN_SERIES

    @Inject
    lateinit var getNextInSeries: GetNextInSeriesUseCase

    override fun read(state: Preferences) = state.toNextInSeriesSettings()

    override fun write(state: MutablePreferences, settings: NextInSeriesSettings) =
        state.putNextInSeriesSettings(settings)

    override suspend fun redraw(glanceId: GlanceId) =
        NextInSeriesGlanceWidget(getNextInSeries).update(this, glanceId)

    @Composable
    override fun SettingsScreen(
        settings: NextInSeriesSettings,
        names: LibraryNames,
        onChange: (NextInSeriesSettings) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    ) = NextInSeriesSettingsScreen(settings, names, onChange, onSave, onCancel, onRescan)
}
