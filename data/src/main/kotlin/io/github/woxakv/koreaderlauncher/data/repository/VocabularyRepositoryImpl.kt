package io.github.woxakv.koreaderlauncher.data.repository

import android.database.sqlite.SQLiteException
import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsDatabaseCopier
import io.github.woxakv.koreaderlauncher.data.local.db.VocabBookOptionDto
import io.github.woxakv.koreaderlauncher.data.local.db.VocabWordDto
import io.github.woxakv.koreaderlauncher.data.local.db.VocabularySqliteDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.KOREADER_ROOT_PATH
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.StorageAccessLocalDataSource
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.model.VocabBookOption
import io.github.woxakv.koreaderlauncher.domain.model.VocabWord
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository
import javax.inject.Inject

class VocabularyRepositoryImpl @Inject constructor(
    private val storageAccessLocalDataSource: StorageAccessLocalDataSource,
    private val koreaderFileResolver: KoreaderFileResolver,
    private val statisticsDatabaseCopier: StatisticsDatabaseCopier,
    private val vocabularySqliteDataSource: VocabularySqliteDataSource,
) : VocabularyRepository {

    override suspend fun getAllWords(forceRefresh: Boolean): Try<List<VocabWord>> {
        val vocabDocumentFile = resolveVocabDocumentFile()
            ?: return Try.Failure(KoreaderError.VocabularyUnavailable)

        // Retried once on SQLiteException specifically: our own locking can't
        // stop KOReader itself from writing vocabulary_builder.sqlite3
        // mid-copy, which can hand us a transient, partially-written
        // snapshot. A fresh copy+read almost always succeeds; other
        // exceptions aren't retried since trying again won't fix them. The
        // retry always forces a real copy: the source's signature can look
        // unchanged milliseconds later, and an unforced retry would re-read
        // the same bad cached bytes.
        return try {
            readAllWords(vocabDocumentFile, forceRefresh)
        } catch (firstAttempt: SQLiteException) {
            try {
                readAllWords(vocabDocumentFile, forceRefresh = true)
            } catch (t: Throwable) {
                Try.Failure(KoreaderError.VocabularyUnavailable)
            }
        } catch (t: Throwable) {
            Try.Failure(KoreaderError.VocabularyUnavailable)
        }
    }

    override suspend fun getAvailableBooks(forceRefresh: Boolean): Try<List<VocabBookOption>> {
        val vocabDocumentFile = resolveVocabDocumentFile()
            ?: return Try.Failure(KoreaderError.VocabularyUnavailable)

        // Same retry, and same forced copy on it, as getAllWords() above.
        return try {
            readAvailableBooks(vocabDocumentFile, forceRefresh)
        } catch (firstAttempt: SQLiteException) {
            try {
                readAvailableBooks(vocabDocumentFile, forceRefresh = true)
            } catch (t: Throwable) {
                Try.Failure(KoreaderError.VocabularyUnavailable)
            }
        } catch (t: Throwable) {
            Try.Failure(KoreaderError.VocabularyUnavailable)
        }
    }

    private suspend fun resolveVocabDocumentFile(): DocumentFile? {
        val koreaderTreeUriString = storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER)
            ?: return null

        val koreaderRoot = storageAccessLocalDataSource.resolveGrantedRoot(koreaderTreeUriString)
            ?: return null

        return koreaderFileResolver.resolve(koreaderRoot, VOCAB_PATH)
    }

    private suspend fun readAllWords(
        vocabDocumentFile: DocumentFile,
        forceRefresh: Boolean,
    ): Try<List<VocabWord>> = statisticsDatabaseCopier.withCachedDatabase(
        vocabDocumentFile,
        cacheFileName = VOCAB_CACHE_FILE_NAME,
        forceRefresh = forceRefresh,
    ) { dbFile ->
        val rows = vocabularySqliteDataSource.getAllWords(dbFile)
        Try.Success(rows.map { it.toDomain() })
    }

    private suspend fun readAvailableBooks(
        vocabDocumentFile: DocumentFile,
        forceRefresh: Boolean,
    ): Try<List<VocabBookOption>> = statisticsDatabaseCopier.withCachedDatabase(
        vocabDocumentFile,
        cacheFileName = VOCAB_CACHE_FILE_NAME,
        forceRefresh = forceRefresh,
    ) { dbFile ->
        val rows = vocabularySqliteDataSource.getAvailableBooks(dbFile)
        Try.Success(rows.map { it.toDomain() })
    }

    private fun VocabWordDto.toDomain() = VocabWord(
        word = word,
        titleId = titleId,
        bookTitle = bookTitle,
        createTime = createTime,
        reviewTime = reviewTime,
        dueTime = dueTime,
        reviewCount = reviewCount,
        streakCount = streakCount,
        prevContext = prevContext,
        nextContext = nextContext,
    )

    private fun VocabBookOptionDto.toDomain() = VocabBookOption(
        titleId = titleId,
        name = name,
    )

    private companion object {
        const val VOCAB_PATH = "$KOREADER_ROOT_PATH/settings/vocabulary_builder.sqlite3"
        const val VOCAB_CACHE_FILE_NAME = "vocabulary_builder_cache.sqlite3"
    }
}
