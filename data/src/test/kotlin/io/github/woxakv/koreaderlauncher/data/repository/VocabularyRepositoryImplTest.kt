package io.github.woxakv.koreaderlauncher.data.repository

import android.database.sqlite.SQLiteException
import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsDatabaseCopier
import io.github.woxakv.koreaderlauncher.data.local.db.VocabularySqliteDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.StorageAccessLocalDataSource
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

// Robolectric only so a real SQLiteException can be constructed.
@RunWith(RobolectricTestRunner::class)
class VocabularyRepositoryImplTest {

    // Mirrors the private constant in VocabularyRepositoryImpl.
    private val vocabPath = "/storage/emulated/0/koreader/settings/vocabulary_builder.sqlite3"

    private val storageAccessLocalDataSource = mockk<StorageAccessLocalDataSource>()
    private val koreaderFileResolver = mockk<KoreaderFileResolver>()
    private val statisticsDatabaseCopier = mockk<StatisticsDatabaseCopier>()
    private val vocabularySqliteDataSource = mockk<VocabularySqliteDataSource>()

    private val repository = VocabularyRepositoryImpl(
        storageAccessLocalDataSource,
        koreaderFileResolver,
        statisticsDatabaseCopier,
        vocabularySqliteDataSource,
    )

    private val koreaderRoot = mockk<DocumentFile>(relaxed = true)
    private val vocabDocumentFile = mockk<DocumentFile>(relaxed = true)
    private val dbFile = File("fake_vocab_cache_for_test.sqlite3")

    /** The `forceRefresh` argument of every withCachedDatabase() call, in order. */
    private val forceRefreshArgs = mutableListOf<Boolean>()

    @Before
    fun setUp() {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns "content://tree/primary:koreader"
        every { storageAccessLocalDataSource.resolveGrantedRoot("content://tree/primary:koreader") } returns koreaderRoot
        every { koreaderFileResolver.resolve(koreaderRoot, vocabPath) } returns vocabDocumentFile
        coEvery { vocabularySqliteDataSource.getAllWords(dbFile) } returns emptyList()
        coEvery { vocabularySqliteDataSource.getAvailableBooks(dbFile) } returns emptyList()
    }

    /** First withCachedDatabase() call throws [SQLiteException]; later ones run the block. */
    private fun stubCopierFailingFirstAttempt() {
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase<Any?>(vocabDocumentFile, any(), any(), any())
        } coAnswers {
            forceRefreshArgs += arg<Boolean>(2)
            if (forceRefreshArgs.size == 1) throw SQLiteException("partially-written snapshot")
            arg<suspend (File) -> Any?>(3).invoke(dbFile)
        }
    }

    private fun stubCopierAlwaysSucceeding() {
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase<Any?>(vocabDocumentFile, any(), any(), any())
        } coAnswers {
            forceRefreshArgs += arg<Boolean>(2)
            arg<suspend (File) -> Any?>(3).invoke(dbFile)
        }
    }

    @Test
    fun `getAllWords retry after SQLiteException forces a real copy regardless of the caller`() = runBlocking {
        for (callerForceRefresh in listOf(false, true)) {
            forceRefreshArgs.clear()
            stubCopierFailingFirstAttempt()

            val result = repository.getAllWords(forceRefresh = callerForceRefresh)

            assertTrue(result is Try.Success)
            assertEquals(listOf(callerForceRefresh, true), forceRefreshArgs)
        }
    }

    @Test
    fun `getAvailableBooks retry after SQLiteException forces a real copy regardless of the caller`() = runBlocking {
        for (callerForceRefresh in listOf(false, true)) {
            forceRefreshArgs.clear()
            stubCopierFailingFirstAttempt()

            val result = repository.getAvailableBooks(forceRefresh = callerForceRefresh)

            assertTrue(result is Try.Success)
            assertEquals(listOf(callerForceRefresh, true), forceRefreshArgs)
        }
    }

    @Test
    fun `a successful first attempt passes the caller's forceRefresh through unchanged`() = runBlocking {
        stubCopierAlwaysSucceeding()

        repository.getAllWords()
        repository.getAllWords(forceRefresh = true)
        repository.getAvailableBooks()
        repository.getAvailableBooks(forceRefresh = true)

        assertEquals(listOf(false, true, false, true), forceRefreshArgs)
    }
}
