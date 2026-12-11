package io.github.woxakv.koreaderlauncher.data.local.srs

import io.github.woxakv.koreaderlauncher.core.coroutines.StandardDispatcherProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Drives the real [VocabReviewDatabaseHelper] against Robolectric's
 * per-test app data directory, so the schema itself is exercised rather
 * than mocked.
 */
@RunWith(RobolectricTestRunner::class)
class VocabDefinitionCacheSqliteDataSourceTest {

    private lateinit var helper: VocabReviewDatabaseHelper
    private lateinit var dataSource: VocabDefinitionCacheSqliteDataSource

    @Before
    fun setUp() {
        helper = VocabReviewDatabaseHelper(RuntimeEnvironment.getApplication())
        dataSource = VocabDefinitionCacheSqliteDataSource(helper, StandardDispatcherProvider())
    }

    @After
    fun tearDown() {
        helper.close()
        RuntimeEnvironment.getApplication().deleteDatabase(VocabReviewDatabaseHelper.DATABASE_NAME)
    }

    @Test
    fun `reports a word never put as absent`() = runBlocking {
        assertNull(dataSource.get(WORD))
    }

    @Test
    fun `round-trips a resolved hit exactly`() = runBlocking {
        val definition = VocabDefinitionCacheDto(
            word = WORD,
            text = "an explanation that is self-evident",
            language = "de",
            dictionaryName = "Duden",
        )

        dataSource.put(definition)

        assertEquals(definition, dataSource.get(WORD))
    }

    @Test
    fun `round-trips the not-found shape without being dropped or treated as absent`() = runBlocking {
        val notFound = VocabDefinitionCacheDto(
            word = WORD,
            text = null,
            language = null,
            dictionaryName = null,
        )

        dataSource.put(notFound)

        assertEquals(notFound, dataSource.get(WORD))
    }

    @Test
    fun `overwrites an existing row rather than erroring on re-put`() = runBlocking {
        dataSource.put(
            VocabDefinitionCacheDto(
                word = WORD,
                text = "first resolution",
                language = "de",
                dictionaryName = "Duden",
            ),
        )

        val updated = VocabDefinitionCacheDto(
            word = WORD,
            text = "second resolution",
            language = "en",
            dictionaryName = "Collins",
        )
        dataSource.put(updated)

        assertEquals(updated, dataSource.get(WORD))
    }

    @Test
    fun `a fresh database file creates both tables on first open`() = runBlocking {
        val db = helper.writableDatabase

        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(VocabReviewDatabaseHelper.TABLE_NAME),
        ).use { cursor -> assertEquals(1, cursor.count) }

        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(VocabReviewDatabaseHelper.TABLE_NAME_DEFINITIONS),
        ).use { cursor -> assertEquals(1, cursor.count) }
    }

    private companion object {
        const val WORD = "Selbstverständlich"
    }
}
