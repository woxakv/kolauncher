package io.github.woxakv.koreaderlauncher.data.local.db

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `@Singleton` is load-bearing: the connection cache below is only a cache if
 * every caller shares one instance (same reason as
 * `StarDictIndexCacheDataSource`).
 */
@Singleton
class VocabularySqliteDataSource @Inject constructor(
    private val dispatcherProvider: DispatcherProvider,
) {
    private data class CachedConnection(val db: SQLiteDatabase, val lastModified: Long, val length: Long)

    /**
     * One open connection per database path, reused across queries, each
     * stamped with the file's `lastModified()`/`length()` at open time.
     *
     * Unlike `StarDictIndexCacheDataSource`'s write-once index files, this
     * file gets replaced in place (temp file renamed over it) whenever the
     * local copy is refreshed. A connection kept open across that rename
     * keeps reading the old inode, silently serving stale vocabulary. So a
     * stamp mismatch closes and reopens the connection, whoever replaced the
     * file and however.
     */
    private val openDatabases = ConcurrentHashMap<String, CachedConnection>()

    suspend fun getAllWords(dbFile: File): List<VocabWordDto> = withContext(dispatcherProvider.io) {
        connectionFor(dbFile).rawQuery(
            "SELECT v.word, t.id AS title_id, t.name AS book_title, v.create_time, v.review_time, " +
                "v.due_time, v.review_count, v.streak_count, v.prev_context, v.next_context " +
                "FROM vocabulary v LEFT JOIN title t ON v.title_id = t.id ORDER BY v.due_time",
            null,
        ).use { cursor ->
            val rows = mutableListOf<VocabWordDto>()
            while (cursor.moveToNext()) {
                rows += VocabWordDto(
                    word = cursor.getString(cursor.getColumnIndexOrThrow("word")),
                    titleId = cursor.getNullableLong("title_id"),
                    bookTitle = cursor.getNullableString("book_title"),
                    createTime = cursor.getLong(cursor.getColumnIndexOrThrow("create_time")),
                    reviewTime = cursor.getNullableLong("review_time"),
                    dueTime = cursor.getLong(cursor.getColumnIndexOrThrow("due_time")),
                    reviewCount = cursor.getInt(cursor.getColumnIndexOrThrow("review_count")),
                    streakCount = cursor.getInt(cursor.getColumnIndexOrThrow("streak_count")),
                    prevContext = cursor.getNullableString("prev_context"),
                    nextContext = cursor.getNullableString("next_context"),
                )
            }
            rows
        }
    }

    suspend fun getAvailableBooks(dbFile: File): List<VocabBookOptionDto> = withContext(dispatcherProvider.io) {
        connectionFor(dbFile).rawQuery(
            "SELECT DISTINCT t.id, t.name FROM vocabulary v JOIN title t ON v.title_id = t.id " +
                "WHERE t.name IS NOT NULL ORDER BY t.name",
            null,
        ).use { cursor ->
            val rows = mutableListOf<VocabBookOptionDto>()
            while (cursor.moveToNext()) {
                rows += VocabBookOptionDto(
                    titleId = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                )
            }
            rows
        }
    }

    // Test-only teardown hook: production connections live for the process.
    internal fun closeAllConnections() {
        openDatabases.values.forEach { it.db.close() }
        openDatabases.clear()
    }

    private fun Cursor.getNullableLong(column: String): Long? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getLong(index)
    }

    private fun Cursor.getNullableString(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    // compute rather than get-then-put, so two concurrent callers can't both
    // decide to reopen and leak a connection.
    private fun connectionFor(dbFile: File): SQLiteDatabase =
        openDatabases.compute(dbFile.path) { _, cached ->
            val lastModified = dbFile.lastModified()
            val length = dbFile.length()
            if (cached != null && cached.lastModified == lastModified && cached.length == length) {
                cached
            } else {
                cached?.db?.close()
                CachedConnection(
                    db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY),
                    lastModified = lastModified,
                    length = length,
                )
            }
        }!!.db
}
