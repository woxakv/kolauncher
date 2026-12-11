package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.scheduler.LastReturnHomeRefreshStore
import kotlinx.coroutines.flow.first
import java.time.Instant
import javax.inject.Inject

/** Epoch millis in the app's shared DataStore<Preferences>. */
class DataStoreLastReturnHomeRefreshStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : LastReturnHomeRefreshStore {

    private val key = longPreferencesKey("reading_widgets_return_home_refresh_at")

    override suspend fun lastRefreshAt(): Instant? =
        dataStore.data.first()[key]?.let(Instant::ofEpochMilli)

    override suspend fun setLastRefreshAt(instant: Instant) {
        dataStore.edit { it[key] = instant.toEpochMilli() }
    }
}
