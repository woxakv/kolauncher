package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.model.ActivityHeatmapSettings
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.presentation.stats.ActivityHeatmapSettingsScreen
import javax.inject.Inject

/** A Reading activity heatmap's settings screen. */
@AndroidEntryPoint
class CalendarGridGraphConfigureActivity : LibraryWidgetConfigureActivity<ActivityHeatmapSettings>() {
    override val kind = ReadingWidgetKind.ACTIVITY_HEATMAP

    @Inject
    lateinit var getDailyReadingStats: GetDailyReadingStatsUseCase

    // It shows no Library, so adding it starts no scan.
    override val scansLibrary = false

    override fun read(state: Preferences) = state.toActivityHeatmapSettings()

    override fun write(state: MutablePreferences, settings: ActivityHeatmapSettings) =
        state.putActivityHeatmapSettings(settings)

    override suspend fun redraw(glanceId: GlanceId) =
        CalendarGridGraphGlanceWidget(getDailyReadingStats).update(this, glanceId)

    @Composable
    override fun SettingsScreen(
        settings: ActivityHeatmapSettings,
        names: LibraryNames,
        onChange: (ActivityHeatmapSettings) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    ) = ActivityHeatmapSettingsScreen(settings, onChange, onSave, onCancel)
}
