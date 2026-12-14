package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The dictionaries the user unselected, by folder name. The unselected are kept, not the selected, so that a
 * dictionary added later starts selected. One more key on the shared DataStore<Preferences>.
 */
@Singleton
class VocabDictionarySelectionLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val disabledKey = stringSetPreferencesKey("vocab_disabled_dictionaries")

    suspend fun disabled(): Set<String> = dataStore.data.first()[disabledKey].orEmpty()

    suspend fun setDisabled(folders: Set<String>) {
        dataStore.edit { it[disabledKey] = folders }
    }
}
