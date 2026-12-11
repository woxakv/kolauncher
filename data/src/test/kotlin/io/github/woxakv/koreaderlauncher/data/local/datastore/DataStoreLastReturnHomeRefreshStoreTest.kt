package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.time.Instant

class DataStoreLastReturnHomeRefreshStoreTest {

    private val dataStore: DataStore<Preferences> = File.createTempFile("last_refresh_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }

    @Test
    fun `a fresh install has never refreshed on return home`() = runTest {
        assertNull(DataStoreLastReturnHomeRefreshStore(dataStore).lastRefreshAt())
    }

    @Test
    fun `the last refresh time is remembered across restarts`() = runTest {
        val at = Instant.parse("2026-12-07T18:00:00.123Z")

        DataStoreLastReturnHomeRefreshStore(dataStore).setLastRefreshAt(at)

        assertEquals(at, DataStoreLastReturnHomeRefreshStore(dataStore).lastRefreshAt())
    }
}
