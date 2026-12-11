package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.ContextSentence
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDay
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDayState
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDayStore
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/** In the app's shared DataStore<Preferences>. */
class DataStoreWordOfTheDayStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : WordOfTheDayStore {

    private val wordKey = stringPreferencesKey("word_of_the_day_word")
    private val epochDayKey = longPreferencesKey("word_of_the_day_epoch_day")
    private val shownKey = stringSetPreferencesKey("word_of_the_day_shown")

    private val definitionKey = stringPreferencesKey("word_of_the_day_definition")
    private val contextBeforeKey = stringPreferencesKey("word_of_the_day_context_before")
    private val contextAfterKey = stringPreferencesKey("word_of_the_day_context_after")
    private val bookTitleKey = stringPreferencesKey("word_of_the_day_book_title")

    override suspend fun load(): WordOfTheDayState {
        val preferences = dataStore.data.first()
        return WordOfTheDayState(
            word = preferences[wordKey],
            date = preferences[epochDayKey]?.let(LocalDate::ofEpochDay),
            shown = preferences[shownKey].orEmpty(),
            content = content(preferences),
        )
    }

    private fun content(preferences: Preferences): WordOfTheDay.Word? {
        val word = preferences[wordKey] ?: return null
        val before = preferences[contextBeforeKey]
        val after = preferences[contextAfterKey]
        return WordOfTheDay.Word(
            word = word,
            definition = preferences[definitionKey] ?: return null,
            context = if (before == null || after == null) null else ContextSentence(before, word, after),
            bookTitle = preferences[bookTitleKey],
        )
    }

    override suspend fun save(state: WordOfTheDayState) {
        dataStore.edit { preferences ->
            val word = state.word
            val date = state.date
            preferences.put(wordKey, word)
            if (date == null) preferences.remove(epochDayKey) else preferences[epochDayKey] = date.toEpochDay()
            preferences[shownKey] = state.shown
            preferences.put(definitionKey, state.content?.definition)
            preferences.put(contextBeforeKey, state.content?.context?.before)
            preferences.put(contextAfterKey, state.content?.context?.after)
            preferences.put(bookTitleKey, state.content?.bookTitle)
        }
    }

    private fun MutablePreferences.put(key: Preferences.Key<String>, value: String?) {
        if (value == null) remove(key) else set(key, value)
    }
}
