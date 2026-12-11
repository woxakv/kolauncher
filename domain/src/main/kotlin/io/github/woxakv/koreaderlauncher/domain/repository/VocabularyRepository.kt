package io.github.woxakv.koreaderlauncher.domain.repository

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.model.VocabBookOption
import io.github.woxakv.koreaderlauncher.domain.model.VocabWord

interface VocabularyRepository {
    suspend fun getAllWords(forceRefresh: Boolean = false): Try<List<VocabWord>>
    suspend fun getAvailableBooks(forceRefresh: Boolean = false): Try<List<VocabBookOption>>
}
