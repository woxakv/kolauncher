package io.github.woxakv.koreaderlauncher.data.library

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import io.github.woxakv.koreaderlauncher.data.local.saf.FolderListing
import io.github.woxakv.koreaderlauncher.data.local.saf.KOREADER_ROOT_PATH
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedFile
import io.github.woxakv.koreaderlauncher.domain.library.BookFormat
import java.io.File
import java.io.FileNotFoundException

/** The name of the cache in KOReader's settings folder, and of the copy kept of it. */
internal const val COVER_BROWSER_DATABASE = "bookinfo_cache.sqlite3"

/** One finished row of CoverBrowser's `bookinfo` table. [size] and [modified] (seconds) date it. */
internal class CacheRow(
    private val size: Long,
    private val modified: Long,
    private val metadata: BookMetadata,
    private val pages: Int?,
) {
    /** Whether the row was made from the version of the file that [book] is. */
    fun describes(book: IndexedBook): Boolean = size == book.size && modified == book.modified / 1000

    fun applyTo(book: IndexedBook, details: KoreaderDetails): KoreaderDetails {
        val fixedLayout = BookFormat.of(book.path)?.fixedLayout == true
        return details.copy(cache = metadata, cachedPages = pages?.takeIf { fixedLayout && it > 0 })
    }
}

/**
 * CoverBrowser's `bookinfo_cache.sqlite3`, copied to [copy] because SQLite can't open it where it is,
 * and only copied again once it changes. The cover pixels in it are never read.
 */
internal class CoverBrowserCache(private val copy: File) {

    private val walCopy get() = File("${copy.path}-wal")
    private val versionFile get() = File("${copy.path}.version")

    /** Rows by book path. Empty without a cache; throws if there is one that can't be read. */
    fun rows(koreader: FolderListing): Map<String, CacheRow> {
        val path = "$KOREADER_ROOT_PATH/settings/$COVER_BROWSER_DATABASE"
        val database = koreader.find(path) ?: return emptyMap()
        // KOReader writes in WAL mode, so new rows can be in the log alone.
        val wal = koreader.find("$path-wal")
        val version = listOfNotNull(database, wal).joinToString { "${it.uri}|${it.size}|${it.lastModified}" }
        try {
            if (!copy.exists() || !versionFile.exists() || versionFile.readText() != version) {
                delete()
                copy(koreader, database, copy)
                wal?.let { copy(koreader, it, walCopy) }
                versionFile.writeText(version)
            }
            return query()
        } catch (throwable: Throwable) {
            delete()
            throw throwable
        }
    }

    private fun delete() {
        listOf(versionFile, copy, walCopy, File("${copy.path}-shm")).forEach { it.delete() }
    }

    private fun copy(koreader: FolderListing, source: ListedFile, target: File) {
        val stream = koreader.open(source) ?: throw FileNotFoundException(source.uri)
        stream.use { input -> target.outputStream().use { input.copyTo(it) } }
    }

    // Writable, so SQLite can recover the write-ahead log of this private copy.
    private fun query(): Map<String, CacheRow> =
        SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE).use { database ->
            database.rawQuery(
                "SELECT directory, filename, filesize, filemtime, ignore_meta, pages, title, authors, series, " +
                    "series_index FROM bookinfo WHERE in_progress = 0",
                null,
            ).use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        put(cursor.getString(0) + cursor.getString(1), row(cursor))
                    }
                }
            }
        }

    /** Reads the columns by their position in [query]. */
    private fun row(cursor: Cursor): CacheRow {
        val ignored = cursor.getString(4) != null
        val metadata = if (ignored) {
            BookMetadata()
        } else {
            BookMetadata(
                title = cursor.text(6),
                authors = authorList(cursor.text(7)),
                series = cursor.text(8),
                seriesNumber = if (cursor.isNull(9)) null else cursor.getDouble(9),
            )
        }
        return CacheRow(
            size = cursor.getLong(2),
            modified = cursor.getLong(3),
            metadata = metadata,
            pages = if (cursor.isNull(5)) null else cursor.getInt(5),
        )
    }

    private fun Cursor.text(column: Int): String? = getString(column)?.trim()?.ifEmpty { null }
}

/** KOReader keeps several authors in one string, a line each. */
internal fun authorList(authors: String?): List<String> =
    authors?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
