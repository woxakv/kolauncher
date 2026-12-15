package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.model.ActivityHeatmapSettings
import io.github.woxakv.koreaderlauncher.domain.model.ActivityMetric
import io.github.woxakv.koreaderlauncher.domain.model.ActivityRange
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityHeatmapSettingsStateTest {

    @Test
    fun `a heatmap nobody configured shows six months of pages read`() {
        assertEquals(ActivityHeatmapSettings(), emptyPreferences().toActivityHeatmapSettings())
    }

    @Test
    fun `the range and metric are kept as chosen`() {
        val chosen = ActivityHeatmapSettings(ActivityRange.TWELVE_MONTHS, ActivityMetric.TIME_READ)
        val prefs = mutablePreferencesOf()
        prefs.putActivityHeatmapSettings(chosen)

        assertEquals(chosen, prefs.toActivityHeatmapSettings())
    }

    @Test
    fun `a stored value no longer known falls back to the default`() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("activity_heatmap_range") to "TWO_YEARS",
            stringPreferencesKey("activity_heatmap_metric") to "BOOKS_READ",
        )

        assertEquals(ActivityHeatmapSettings(), prefs.toActivityHeatmapSettings())
    }

    @Test
    fun `choosing one setting leaves the other as it was`() {
        val prefs = mutablePreferencesOf()
        prefs.putActivityHeatmapSettings(ActivityHeatmapSettings(range = ActivityRange.ONE_MONTH))
        val saved = prefs.toActivityHeatmapSettings()
        prefs.putActivityHeatmapSettings(saved.copy(metric = ActivityMetric.TIME_READ))

        assertEquals(ActivityHeatmapSettings(ActivityRange.ONE_MONTH, ActivityMetric.TIME_READ), prefs.toActivityHeatmapSettings())
    }
}
