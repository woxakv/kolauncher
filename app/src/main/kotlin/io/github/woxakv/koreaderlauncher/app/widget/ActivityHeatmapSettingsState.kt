package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.model.ActivityHeatmapSettings
import io.github.woxakv.koreaderlauncher.domain.model.ActivityMetric
import io.github.woxakv.koreaderlauncher.domain.model.ActivityRange

/* How one Reading activity heatmap's settings are kept in its Glance state. Nothing stored means the default. */

private val RANGE = stringPreferencesKey("activity_heatmap_range")
private val METRIC = stringPreferencesKey("activity_heatmap_metric")

internal fun Preferences.toActivityHeatmapSettings(): ActivityHeatmapSettings {
    val defaults = ActivityHeatmapSettings()
    return ActivityHeatmapSettings(
        range = ActivityRange.entries.firstOrNull { it.name == this[RANGE] } ?: defaults.range,
        metric = ActivityMetric.entries.firstOrNull { it.name == this[METRIC] } ?: defaults.metric,
    )
}

internal fun MutablePreferences.putActivityHeatmapSettings(settings: ActivityHeatmapSettings) {
    this[RANGE] = settings.range.name
    this[METRIC] = settings.metric.name
}
