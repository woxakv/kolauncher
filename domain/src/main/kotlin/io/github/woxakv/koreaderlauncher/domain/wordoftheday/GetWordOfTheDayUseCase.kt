package io.github.woxakv.koreaderlauncher.domain.wordoftheday

import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.core.time.today
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.model.VocabWord
import io.github.woxakv.koreaderlauncher.domain.repository.ALLOW_KOREADER_ACCESS
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

private val WHITESPACE = Regex("\\s+")

private const val NO_WORDS = "No vocabulary words yet"
private const val NO_MATCH = "No words match your filter"
private const val NO_DEFINITIONS = "No definitions found"

/** What a Word of the day widget shows right now. */
class GetWordOfTheDayUseCase(
    private val storageAccess: StorageAccessRepository,
    private val vocabulary: VocabularyRepository,
    private val filter: VocabFilterRepository,
    private val definitions: VocabDefinitionRepository,
    private val store: WordOfTheDayStore,
    private val time: TimeProvider,
    private val random: Random = Random.Default,
) {
    /** One caller at a time, so that widgets refreshing together can't each pick their own word. */
    private val picking = Mutex()

    suspend operator fun invoke(): WordOfTheDay = picking.withLock {
        if (!storageAccess.hasAccess(StorageTarget.KOREADER)) {
            return@withLock WordOfTheDay.Empty(ALLOW_KOREADER_ACCESS, WordOfTheDayTap.OpenKoreaderAccess)
        }
        val today = time.today()
        val state = store.load()
        // What has been on show today, which a read that fails for a moment must not replace.
        val todays = state.content?.takeIf { state.date == today }
        // With nothing shown today, a failed read counts as no words: KOReader only creates the
        // database on the first lookup.
        val words = vocabulary.getAllWords().getOrNull() ?: return@withLock todays ?: empty(NO_WORDS)
        if (words.isEmpty()) return@withLock empty(NO_WORDS)

        val selection = filter.getSelection()
        val candidates = words
            .filter { selection == null || it.titleId in selection.selectedBookIds }
            .distinctBy { it.word }
        if (candidates.isEmpty() || selection?.selectedLanguages?.isEmpty() == true) {
            return@withLock empty(NO_MATCH)
        }

        val current = candidates.firstOrNull { it.word == todays?.word }
        if (current != null) {
            val definition = definitionOrNull(current) ?: return@withLock todays!!
            val content = eligible(current, definition, selection)
            if (content != null) {
                if (content != todays) store.save(state.copy(content = content))
                return@withLock content
            }
        }
        pick(candidates, selection, state, today)
            // Nothing eligible: either the language filter hid every definition, or there is none.
            ?: empty(
                if (selection != null && candidates.any { eligible(it, selection = null) != null }) {
                    NO_MATCH
                } else {
                    NO_DEFINITIONS
                },
            )
    }

    private fun empty(message: String) = WordOfTheDay.Empty(message, WordOfTheDayTap.OpenVocabulary)

    /** A random word not yet shown this round; when none is left, a new round starts. */
    private suspend fun pick(
        candidates: List<VocabWord>,
        selection: VocabFilterSelection?,
        state: WordOfTheDayState,
        today: LocalDate,
    ): WordOfTheDay.Word? {
        var shown = state.shown
        var picked = firstEligible(candidates.filterNot { it.word in shown }.shuffled(random), selection)
        if (picked == null) {
            // Only the candidates start over: words the filter hides now keep their turn taken.
            shown = shown - candidates.mapTo(mutableSetOf()) { it.word }
            // The last word goes to the back, so a new round does not repeat it straight away.
            picked = firstEligible(candidates.shuffled(random).sortedBy { it.word == state.word }, selection)
        }
        if (picked != null) store.save(WordOfTheDayState(picked.word, today, shown + picked.word, picked))
        return picked
    }

    private suspend fun firstEligible(words: List<VocabWord>, selection: VocabFilterSelection?): WordOfTheDay.Word? {
        for (word in words) {
            val found = eligible(word, selection)
            if (found != null) return found
        }
        return null
    }

    /** Null if the dictionaries can't be read just now, which says nothing about the word. */
    private suspend fun definitionOrNull(word: VocabWord): VocabDefinition? = try {
        definitions.lookupDefinition(word.word).getOrNull()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        null
    }

    private suspend fun eligible(word: VocabWord, selection: VocabFilterSelection?): WordOfTheDay.Word? {
        val definition = definitions.lookupDefinition(word.word).getOrNull() ?: return null
        return eligible(word, definition, selection)
    }

    /** Null unless [word]'s [definition] has a text, in a language the filter lets through. */
    private fun eligible(
        word: VocabWord,
        definition: VocabDefinition,
        selection: VocabFilterSelection?,
    ): WordOfTheDay.Word? {
        val text = definition.text?.takeIf { it.isNotBlank() } ?: return null
        if (selection != null && definition.language !in selection.selectedLanguages) return null
        return content(word, text)
    }

    private fun content(word: VocabWord, definition: String): WordOfTheDay.Word {
        val before = word.prevContext.orEmpty().replace(WHITESPACE, " ").trimStart()
        val after = word.nextContext.orEmpty().replace(WHITESPACE, " ").trimEnd()
        return WordOfTheDay.Word(
            word = word.word,
            definition = definition.replace(WHITESPACE, " ").trim(),
            context = if (before.isBlank() && after.isBlank()) null else ContextSentence(before, word.word, after),
            bookTitle = word.bookTitle?.takeIf { it.isNotBlank() },
        )
    }
}
