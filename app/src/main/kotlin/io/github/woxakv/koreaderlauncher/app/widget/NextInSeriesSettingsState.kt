package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings

/* How one Next in series widget's settings are kept in its Glance state. Nothing stored is automatic. */

private val SERIES = stringPreferencesKey("next_in_series_pinned")

internal fun Preferences.toNextInSeriesSettings() = NextInSeriesSettings(series = this[SERIES])

internal fun MutablePreferences.putNextInSeriesSettings(settings: NextInSeriesSettings) {
    val series = settings.series
    if (series == null) remove(SERIES) else this[SERIES] = series
}
