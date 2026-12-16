package io.github.woxakv.koreaderlauncher.domain.wordoftheday

import io.github.woxakv.koreaderlauncher.domain.library.Notice

/** Everything a Word of the day widget displays. A tap anywhere on it follows [tap]. */
sealed interface WordOfTheDay {
    val tap: WordOfTheDayTap

    data class Word(
        val word: String,
        /** The first dictionary hit as one paragraph; the widget truncates it to its size. */
        val definition: String,
        val context: ContextSentence?,
        val bookTitle: String?,
    ) : WordOfTheDay {
        override val tap: WordOfTheDayTap get() = WordOfTheDayTap.OpenWord(word)
    }

    data class Empty(val message: Notice, override val tap: WordOfTheDayTap) : WordOfTheDay
}

/** The text the word was looked up in, split so the word can be set in bold. */
data class ContextSentence(val before: String, val word: String, val after: String)

sealed interface WordOfTheDayTap {
    data class OpenWord(val word: String) : WordOfTheDayTap
    data object OpenVocabulary : WordOfTheDayTap
    data object OpenKoreaderAccess : WordOfTheDayTap
}
