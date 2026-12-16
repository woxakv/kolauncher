package io.github.woxakv.koreaderlauncher.presentation.stats

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import io.github.woxakv.koreaderlauncher.domain.model.ActivityHeatmapSettings
import io.github.woxakv.koreaderlauncher.domain.model.ActivityMetric
import io.github.woxakv.koreaderlauncher.domain.model.ActivityRange
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryWidgetSettingsScreen
import io.github.woxakv.koreaderlauncher.presentation.page.OptionsRadioGroup
import io.github.woxakv.koreaderlauncher.presentation.page.SectionGap

/** One Reading activity heatmap's settings: its Activity range and Activity metric. Nothing is kept until [onSave]. */
@Composable
fun ActivityHeatmapSettingsScreen(
    settings: ActivityHeatmapSettings,
    onChange: (ActivityHeatmapSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    LibraryWidgetSettingsScreen(stringResource(R.string.widget_reading_activity), onSave, onCancel, onRescan = null) {
        OptionsRadioGroup(
            title = stringResource(R.string.range),
            options = ActivityRange.entries,
            selected = settings.range,
            label = { it.label },
            onSelect = { onChange(settings.copy(range = it)) },
        )
        SectionGap()
        OptionsRadioGroup(
            title = stringResource(R.string.shade_days_by),
            options = ActivityMetric.entries,
            selected = settings.metric,
            label = { it.label },
            onSelect = { onChange(settings.copy(metric = it)) },
        )
    }
}
