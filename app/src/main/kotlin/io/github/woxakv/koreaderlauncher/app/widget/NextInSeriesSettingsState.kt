package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings

/* How one Next in series widget's settings are kept in its Glance state. Nothing stored is automatic. */

private val SERIES = stringPreferencesKey("next_in_series_pinned")
private val SHOW_COVER = booleanPreferencesKey("next_in_series_show_cover")

internal fun Preferences.toNextInSeriesSettings() =
    NextInSeriesSettings(series = this[SERIES], showCover = this[SHOW_COVER] ?: true)

internal fun MutablePreferences.putNextInSeriesSettings(settings: NextInSeriesSettings) {
    this[SHOW_COVER] = settings.showCover
    val series = settings.series
    if (series == null) remove(SERIES) else this[SERIES] = series
}
