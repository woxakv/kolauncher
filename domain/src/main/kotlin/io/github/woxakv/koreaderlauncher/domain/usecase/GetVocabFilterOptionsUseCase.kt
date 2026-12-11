package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterOptions
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository

/**
 * The choices the vocabulary filter row can offer, derived from what
 * actually exists rather than a fixed list.
 *
 * Deliberately not `Try<T>`-wrapped: filter *options* are advisory UI
 * metadata, not the deck itself, so a failure on either axis degrades to an
 * empty list for that axis instead of blocking the whole filter row - the
 * same graceful-degradation choice [GetVocabDeckUseCase] makes for a single
 * word's definition lookup.
 */
class GetVocabFilterOptionsUseCase(
    private val vocabularyRepository: VocabularyRepository,
    private val getVocabLanguageOptions: GetVocabLanguageOptionsUseCase,
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): VocabFilterOptions = VocabFilterOptions(
        books = vocabularyRepository.getAvailableBooks(forceRefresh).getOrNull().orEmpty(),
        languages = getVocabLanguageOptions().getOrNull().orEmpty(),
    )
}
