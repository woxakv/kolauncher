package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.ContextSentence
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDay
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDayState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

class DataStoreWordOfTheDayStoreTest {

    private val dataStore: DataStore<Preferences> = File.createTempFile("word_of_the_day_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }

    @Test
    fun `a fresh install has picked no word`() = runTest {
        assertEquals(WordOfTheDayState(), DataStoreWordOfTheDayStore(dataStore).load())
    }

    @Test
    fun `the word, its day and the words already shown are remembered across restarts`() = runTest {
        val state = WordOfTheDayState("lucid", LocalDate.of(2026, 3, 10), setOf("lucid", "arcane"))

        DataStoreWordOfTheDayStore(dataStore).save(state)

        assertEquals(state, DataStoreWordOfTheDayStore(dataStore).load())
    }

    @Test
    fun `what was shown for the word is remembered, and replaced with the next one's`() = runTest {
        val store = DataStoreWordOfTheDayStore(dataStore)
        val full = WordOfTheDay.Word("lucid", "Clear.", ContextSentence("a ", "lucid", " dream"), "Dune")
        store.save(WordOfTheDayState("lucid", content = full))
        assertEquals(full, store.load().content)

        val bare = WordOfTheDay.Word("arcane", "Secret.", context = null, bookTitle = null)
        store.save(WordOfTheDayState("arcane", content = bare))

        assertEquals(bare, DataStoreWordOfTheDayStore(dataStore).load().content)
    }
}
