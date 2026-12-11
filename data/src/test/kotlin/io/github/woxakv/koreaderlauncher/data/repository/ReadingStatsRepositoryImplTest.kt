package io.github.woxakv.koreaderlauncher.data.repository

import android.database.sqlite.SQLiteException
import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsDatabaseCopier
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsSqliteDataSource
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
class ReadingStatsRepositoryImplTest {

    // Mirrors the private constant in ReadingStatsRepositoryImpl.
    private val statsPath = "/storage/emulated/0/koreader/settings/statistics.sqlite3"

    private val storageAccessLocalDataSource = mockk<StorageAccessLocalDataSource>()
    private val koreaderFileResolver = mockk<KoreaderFileResolver>()
    private val statisticsDatabaseCopier = mockk<StatisticsDatabaseCopier>()
    private val statisticsSqliteDataSource = mockk<StatisticsSqliteDataSource>()

    private val repository = ReadingStatsRepositoryImpl(
        storageAccessLocalDataSource,
        koreaderFileResolver,
        statisticsDatabaseCopier,
        statisticsSqliteDataSource,
    )

    private val koreaderRoot = mockk<DocumentFile>(relaxed = true)
    private val statsDocumentFile = mockk<DocumentFile>(relaxed = true)
    private val dbFile = File("fake_stats_cache_for_test.sqlite3")

    /** The `forceRefresh` argument of every withCachedDatabase() call, in order. */
    private val forceRefreshArgs = mutableListOf<Boolean>()

    @Before
    fun setUp() {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns "content://tree/primary:koreader"
        every { storageAccessLocalDataSource.resolveGrantedRoot("content://tree/primary:koreader") } returns koreaderRoot
        every { koreaderFileResolver.resolve(koreaderRoot, statsPath) } returns statsDocumentFile
        coEvery { statisticsSqliteDataSource.getDailyStats(dbFile, any()) } returns emptyList()
    }

    /** First withCachedDatabase() call throws [SQLiteException]; later ones run the block. */
    private fun stubCopierFailingFirstAttempt() {
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase<Any?>(statsDocumentFile, any(), any(), any())
        } coAnswers {
            forceRefreshArgs += arg<Boolean>(2)
            if (forceRefreshArgs.size == 1) throw SQLiteException("partially-written snapshot")
            arg<suspend (File) -> Any?>(3).invoke(dbFile)
        }
    }

    @Test
    fun `retry after SQLiteException forces a real copy when the caller did not`() = runBlocking {
        stubCopierFailingFirstAttempt()

        val result = repository.getDailyStats(days = 7, forceRefresh = false)

        assertTrue(result is Try.Success)
        assertEquals(listOf(false, true), forceRefreshArgs)
    }

    @Test
    fun `retry after SQLiteException forces a real copy when the caller already did`() = runBlocking {
        stubCopierFailingFirstAttempt()

        val result = repository.getDailyStats(days = 7, forceRefresh = true)

        assertTrue(result is Try.Success)
        assertEquals(listOf(true, true), forceRefreshArgs)
    }

    @Test
    fun `a successful first attempt passes the caller's forceRefresh through unchanged`() = runBlocking {
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase<Any?>(statsDocumentFile, any(), any(), any())
        } coAnswers {
            forceRefreshArgs += arg<Boolean>(2)
            arg<suspend (File) -> Any?>(3).invoke(dbFile)
        }

        repository.getDailyStats(days = 7)
        repository.getDailyStats(days = 7, forceRefresh = true)

        assertEquals(listOf(false, true), forceRefreshArgs)
    }
}
