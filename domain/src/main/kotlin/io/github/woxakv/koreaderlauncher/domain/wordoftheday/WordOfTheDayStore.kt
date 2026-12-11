package io.github.woxakv.koreaderlauncher.domain.wordoftheday

import java.time.LocalDate

/**
 * [word] was picked on [date]. [shown] holds the words already picked in the current round, so that
 * none repeats until all eligible words have had a turn. [content] is what was last shown for
 * [word], so that it can stay on show while something can't be read.
 */
data class WordOfTheDayState(
    val word: String? = null,
    val date: LocalDate? = null,
    val shown: Set<String> = emptySet(),
    val content: WordOfTheDay.Word? = null,
)

/** Persisted, and shared by every Word of the day widget. */
interface WordOfTheDayStore {
    suspend fun load(): WordOfTheDayState
    suspend fun save(state: WordOfTheDayState)
}
