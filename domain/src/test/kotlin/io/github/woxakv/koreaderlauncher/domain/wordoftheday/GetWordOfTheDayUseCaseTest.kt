package io.github.woxakv.koreaderlauncher.domain.wordoftheday

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.model.VocabBookOption
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.model.VocabWord
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

class GetWordOfTheDayUseCaseTest {

    private var instant = Instant.parse("2026-03-10T09:00:00Z")
    private val clock = object : TimeProvider {
        override fun now(): Instant = instant
        override fun zone(): ZoneId = ZoneOffset.UTC
    }

    private var koreaderAccess = true

    /** Null makes the vocabulary database unreadable. */
    private var words: List<VocabWord>? = emptyList()
    private val dictionary = mutableMapOf<String, VocabDefinition>()
    private val failingLookups = mutableSetOf<String>()
    private val throwingLookups = mutableSetOf<String>()
    private var selection: VocabFilterSelection? = null
    private var stored = WordOfTheDayState()

    private val storageAccess = object : StorageAccessRepository {
        override suspend fun hasAccess(target: StorageTarget) = target == StorageTarget.KOREADER && koreaderAccess
        override suspend fun grantAccess(target: StorageTarget, treeUriString: String): Try<Unit> = Try.Success(Unit)
        override suspend fun grantedTreeUriString(target: StorageTarget): String? = null
        override suspend fun revokeAccess(target: StorageTarget) = Unit
    }
    private val vocabulary = object : VocabularyRepository {
        override suspend fun getAllWords(forceRefresh: Boolean): Try<List<VocabWord>> =
            words?.let { Try.Success(it) } ?: Try.Failure(KoreaderError.VocabularyUnavailable)

        override suspend fun getAvailableBooks(forceRefresh: Boolean): Try<List<VocabBookOption>> =
            Try.Success(emptyList())
    }
    private val filter = object : VocabFilterRepository {
        override suspend fun getSelection() = selection
        override suspend fun setSelection(selection: VocabFilterSelection) = Unit
    }
    private val definitions = object : VocabDefinitionRepository {
        override suspend fun lookupDefinition(word: String, forceRefresh: Boolean): Try<VocabDefinition> {
            if (word in throwingLookups) throw IOException("Can't read the dictionary")
            if (word in failingLookups) return Try.Failure(KoreaderError.VocabularyUnavailable)
            return Try.Success(dictionary[word] ?: VocabDefinition(null, null, null))
        }

        override suspend fun lookupAllDefinitions(word: String): Try<List<VocabDefinition>> = Try.Success(emptyList())
        override suspend fun getAvailableLanguages(): Try<List<String>> = Try.Success(emptyList())
    }
    private val store = object : WordOfTheDayStore {
        override suspend fun load() = stored
        override suspend fun save(state: WordOfTheDayState) {
            stored = state
        }
    }

    private val useCase =
        GetWordOfTheDayUseCase(storageAccess, vocabulary, filter, definitions, store, clock, Random(1))

    private fun vocabWord(
        word: String,
        titleId: Long? = 1L,
        bookTitle: String? = "A Book",
        prev: String? = null,
        next: String? = null,
    ) = VocabWord(word, titleId, bookTitle, 0L, null, 0L, 0, 0, prev, next)

    /** Logs [names] from book [titleId], each defined in [language]. */
    private fun log(vararg names: String, titleId: Long? = 1L, language: String = "en") {
        words = words.orEmpty() + names.map { vocabWord(it, titleId) }
        names.forEach { dictionary[it] = VocabDefinition("meaning of $it", language, "Dict") }
    }

    private fun nextDay() {
        instant = instant.plusSeconds(24 * 60 * 60)
    }

    private suspend fun shownWord() = (useCase() as WordOfTheDay.Word).word

    @Test
    fun `shows a word with its definition, context and book, and opens that word`() = runTest {
        words = listOf(vocabWord("lucid", bookTitle = "Dune", prev = "a very ", next = " dream, she said."))
        dictionary["lucid"] = VocabDefinition("Clear.\n\n• Easy to\n  understand", "en", "Dict")

        val shown = useCase()

        assertEquals(
            WordOfTheDay.Word(
                word = "lucid",
                definition = "Clear. • Easy to understand",
                context = ContextSentence(before = "a very ", word = "lucid", after = " dream, she said."),
                bookTitle = "Dune",
            ),
            shown,
        )
        assertEquals(WordOfTheDayTap.OpenWord("lucid"), shown.tap)
    }

    @Test
    fun `every widget gets the same word for the whole day`() = runTest {
        log("a", "b", "c", "d", "e")

        val first = shownWord()
        instant = Instant.parse("2026-03-10T23:59:00Z")

        assertEquals(List(10) { first }, List(10) { shownWord() })
    }

    @Test
    fun `changes at the first refresh after midnight and repeats no word until all have shown`() = runTest {
        log("a", "b", "c", "d", "e")
        instant = Instant.parse("2026-03-10T23:59:00Z")
        val first = shownWord()
        instant = Instant.parse("2026-03-11T00:01:00Z")
        val second = shownWord()
        assertNotEquals(first, second)

        val round = listOf(first, second) + List(3) { nextDay(); shownWord() }

        assertEquals(setOf("a", "b", "c", "d", "e"), round.toSet())
    }

    @Test
    fun `starts a new round once all have shown, without repeating yesterday's word`() = runTest {
        log("a", "b", "c")
        val days = List(30) { shownWord().also { nextDay() } }

        days.chunked(3).forEach { round -> assertEquals(setOf("a", "b", "c"), round.toSet()) }
        days.zipWithNext().forEach { (yesterday, today) -> assertNotEquals(yesterday, today) }
    }

    @Test
    fun `a single eligible word shows every day`() = runTest {
        log("only")
        assertEquals("only", shownWord())
        nextDay()
        assertEquals("only", shownWord())
    }

    @Test
    fun `words without a definition are never picked`() = runTest {
        log("a", "b")
        words = words.orEmpty() + listOf(vocabWord("undefined"), vocabWord("blank"))
        dictionary["blank"] = VocabDefinition("  ", "en", "Dict")

        val shown = List(10) { shownWord().also { nextDay() } }

        assertEquals(setOf("a", "b"), shown.toSet())
    }

    @Test
    fun `only words passing the book and language filter are picked`() = runTest {
        log("kept", titleId = 1L)
        log("otherBook", titleId = 2L)
        log("noBook", titleId = null)
        log("french", titleId = 1L, language = "fr")
        selection = VocabFilterSelection(selectedBookIds = setOf(1L), selectedLanguages = setOf("en"))

        val shown = List(8) { shownWord().also { nextDay() } }

        assertEquals(setOf("kept"), shown.toSet())
    }

    @Test
    fun `picks another word at once when today's is deleted`() = runTest {
        log("a", "b", "c")
        val first = shownWord()
        words = words.orEmpty().filterNot { it.word == first }

        val replacement = shownWord()

        assertNotEquals(first, replacement)
        assertEquals(replacement, shownWord())
    }

    @Test
    fun `picks another word at once when today's is filtered out`() = runTest {
        log("a", titleId = 1L)
        log("b", titleId = 2L)
        val first = shownWord()
        val otherBook = if (first == "a") 2L else 1L
        selection = VocabFilterSelection(selectedBookIds = setOf(otherBook), selectedLanguages = setOf("en"))

        assertNotEquals(first, shownWord())
    }

    @Test
    fun `narrowing the filter does not forget which other words have shown`() = runTest {
        log("a", "b", titleId = 1L)
        log("c", titleId = 2L)
        val everything: VocabFilterSelection? = null
        selection = VocabFilterSelection(setOf(2L), setOf("en"))
        assertEquals("c", shownWord())
        selection = VocabFilterSelection(setOf(1L), setOf("en"))
        val fromBookOne = List(5) { nextDay(); shownWord() }
        assertEquals(setOf("a", "b"), fromBookOne.toSet())

        selection = everything
        nextDay()

        // "c" has had its turn, so the book one word that was not shown last comes next.
        assertEquals(setOf("a", "b") - fromBookOne.last(), setOf(shownWord()))
    }

    private fun emptyState(message: String, tap: WordOfTheDayTap = WordOfTheDayTap.OpenVocabulary) =
        WordOfTheDay.Empty(message, tap)

    @Test
    fun `missing KOReader access is named and opens the access step`() = runTest {
        log("a")
        koreaderAccess = false

        assertEquals(
            emptyState("Allow access to your KOReader folder", WordOfTheDayTap.OpenKoreaderAccess),
            useCase(),
        )
    }

    @Test
    fun `an empty vocabulary says there are no words yet`() = runTest {
        assertEquals(emptyState("No vocabulary words yet"), useCase())
    }

    @Test
    fun `a vocabulary KOReader has not created yet says there are no words yet`() = runTest {
        words = null

        assertEquals(emptyState("No vocabulary words yet"), useCase())
    }

    @Test
    fun `a filter with no matching book says no words match`() = runTest {
        log("a", titleId = 1L)
        selection = VocabFilterSelection(selectedBookIds = setOf(9L), selectedLanguages = setOf("en"))

        assertEquals(emptyState("No words match your filter"), useCase())
    }

    @Test
    fun `a filter with no matching language says no words match`() = runTest {
        log("a")
        selection = VocabFilterSelection(selectedBookIds = setOf(1L), selectedLanguages = setOf("fr"))

        assertEquals(emptyState("No words match your filter"), useCase())
    }

    @Test
    fun `a filter with every language deselected says no words match`() = runTest {
        words = listOf(vocabWord("undefined"))
        selection = VocabFilterSelection(selectedBookIds = setOf(1L), selectedLanguages = emptySet())

        assertEquals(emptyState("No words match your filter"), useCase())
    }

    @Test
    fun `words with no definition at all say no definitions found`() = runTest {
        words = listOf(vocabWord("undefined"))

        assertEquals(emptyState("No definitions found"), useCase())

        selection = VocabFilterSelection(selectedBookIds = setOf(1L), selectedLanguages = setOf("en"))
        assertEquals(emptyState("No definitions found"), useCase())
    }

    @Test
    fun `today's word stays while the vocabulary can't be read`() = runTest {
        log("a", "b", "c")
        val first = useCase()
        val readable = words
        words = null

        assertEquals(first, useCase())

        words = readable
        assertEquals(first, useCase())
    }

    @Test
    fun `a new day with an unreadable vocabulary has no word of its own to keep`() = runTest {
        log("a")
        useCase()
        nextDay()
        words = null

        assertEquals(emptyState("No vocabulary words yet"), useCase())
    }

    @Test
    fun `today's word stays while its definition can't be looked up`() = runTest {
        log("a", "b", "c")
        val first = useCase() as WordOfTheDay.Word

        failingLookups += first.word
        assertEquals(first, useCase())
        throwingLookups += first.word
        failingLookups.clear()
        assertEquals(first, useCase())

        throwingLookups.clear()
        assertEquals(first, useCase())
    }
}
