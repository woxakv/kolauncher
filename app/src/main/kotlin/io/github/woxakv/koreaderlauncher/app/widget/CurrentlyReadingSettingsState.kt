package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.library.CoverSizeChoice
import io.github.woxakv.koreaderlauncher.domain.library.CurrentlyReadingSettings

/* How one Currently Reading widget's settings are kept in its Glance state. A widget with none is Auto. */

private val COVER_SIZE = stringPreferencesKey("currently_reading_cover_size")
private val SHOW_COVER = booleanPreferencesKey("currently_reading_show_cover")

internal fun Preferences.toCurrentlyReadingSettings() = CurrentlyReadingSettings(
    coverSize = this[COVER_SIZE]?.let { stored -> CoverSizeChoice.entries.firstOrNull { it.name == stored } }
        ?: CoverSizeChoice.AUTO,
    showCover = this[SHOW_COVER] ?: true,
)

internal fun MutablePreferences.putCurrentlyReadingSettings(settings: CurrentlyReadingSettings) {
    this[COVER_SIZE] = settings.coverSize.name
    this[SHOW_COVER] = settings.showCover
}
