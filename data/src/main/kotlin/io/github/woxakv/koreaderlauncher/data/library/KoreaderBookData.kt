package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.lua.BookProgressDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.BookSidecar
import io.github.woxakv.koreaderlauncher.data.local.lua.LuaChunkLoader
import io.github.woxakv.koreaderlauncher.data.local.saf.FolderListing
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedFile
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedSidecarFiles
import io.github.woxakv.koreaderlauncher.data.local.saf.PartialMd5DataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.SidecarLocator
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.luaj.vm2.LuaTable
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val CUSTOM_METADATA = "custom_metadata.lua"

/** Never equal to a list of file versions, so that everything is read again next time. */
private const val UNREAD = "unread"

/** A custom cover keeps the extension of the image the user picked. */
private val CUSTOM_COVERS = IMAGE_EXTENSIONS.map { "cover.$it" }

/**
 * What KOReader knows about each book: CoverBrowser's cache, and the sidecar folder's metadata,
 * custom metadata and custom cover, wherever KOReader keeps them. Anything that can't be read just
 * now keeps what it said before.
 */
class KoreaderBookData @Inject constructor(
    private val store: LibraryIndexStore,
    private val luaChunkLoader: LuaChunkLoader,
    private val sidecarLocator: SidecarLocator,
    private val partialMd5: PartialMd5DataSource,
    private val progressDataSource: BookProgressDataSource,
) {
    /**
     * One look at the folders, to add what they say to books of [booksFolder]; [koreader] is null
     * without KOReader access. CoverBrowser's cache is read at most once, and without [readCache]
     * what it said before stands. Like the listings, a look never sees later changes.
     */
    fun look(booksFolder: FolderListing, koreader: FolderListing?, readCache: Boolean) =
        Look(booksFolder, koreader, readCache)

    inner class Look internal constructor(
        booksFolder: FolderListing,
        private val koreader: FolderListing?,
        private val readCache: Boolean,
    ) {
        private val files = ListedSidecarFiles(booksFolder, koreader, partialMd5)

        // Null keeps what the cache said before.
        private val rows by lazy {
            when {
                !readCache -> null
                koreader == null -> emptyMap()
                else -> runCatching {
                    CoverBrowserCache(store.workFile(COVER_BROWSER_DATABASE)).rows(checkNotNull(koreader))
                }.getOrNull()
            }
        }

        suspend fun addTo(books: List<IndexedBook>): List<IndexedBook> = books.map { book ->
            currentCoroutineContext().ensureActive()
            val details = fromSidecarFolder(book, files, koreaderGranted = koreader != null)
            val cached = rows
            book.copy(
                koreader = when {
                    cached == null -> details
                    else -> cached[book.path]?.takeIf { it.describes(book) }?.applyTo(book, details)
                        ?: details.copy(cache = BookMetadata(), cachedPages = null)
                },
            )
        }
    }

    private suspend fun fromSidecarFolder(
        book: IndexedBook,
        files: ListedSidecarFiles,
        koreaderGranted: Boolean,
    ): KoreaderDetails {
        val failuresBefore = files.failures
        val sidecars = sidecarLocator.locate(book.path, files)
        val customs = sidecarLocator.locate(book.path, files, CUSTOM_METADATA)
        val covers = CUSTOM_COVERS.flatMap { sidecarLocator.locate(book.path, files, it) }
        val copies = sidecars + customs + covers
        val previous = book.koreader
        // A place that can't be listed just now says nothing about what was in it.
        if (files.failures > failuresBefore && previous.mayHaveMoreThan(copies)) {
            return if (koreaderGranted) previous else previous.copy(reading = ReadingState())
        }
        val found = copies.joinToString("\n") { "${it.uri}|${it.size}|${it.lastModified}" }
        // Access coming or going changes what is kept, even from unchanged files.
        val versions = if (koreaderGranted || found.isEmpty()) found else "no KOReader access\n$found"
        if (versions == previous.sidecarVersions) {
            return if (koreaderGranted) previous else previous.copy(reading = ReadingState())
        }

        var allRead = true
        // Newest first, falling back past a copy that can't be read. Null if none can be.
        suspend fun <T : Any> newestReadable(copies: List<ListedFile>, parse: suspend (InputStream) -> T): T? {
            for (copy in copies) {
                read(files, copy, parse)?.let { return it }
                allRead = false
            }
            return null
        }

        var metadata = BookMetadata()
        var reading = ReadingState()
        if (sidecars.isNotEmpty()) {
            val sidecar = newestReadable(sidecars, progressDataSource::parse)
            metadata = sidecar?.metadata() ?: previous.sidecar
            reading = sidecar?.reading() ?: previous.reading
        }
        val custom = if (customs.isEmpty()) {
            BookMetadata()
        } else {
            newestReadable(customs, ::customMetadata) ?: previous.custom
        }
        var customCover: String? = null
        for (cover in covers) {
            val bytes = read(files, cover) { it.readBytes() }
            if (bytes == null) {
                allRead = false
                customCover = previous.customCover
            } else {
                customCover = saveCover(book, cover, bytes)
            }
            if (customCover != null) break
        }
        return previous.copy(
            sidecar = metadata,
            reading = if (koreaderGranted) reading else ReadingState(),
            custom = custom,
            customCover = customCover,
            sidecarVersions = if (allRead) versions else UNREAD,
        )
    }

    /** Whether the last read may have used a file that isn't among [copies]. */
    private fun KoreaderDetails.mayHaveMoreThan(copies: List<ListedFile>): Boolean {
        if (sidecarVersions == UNREAD) return true
        val uris = copies.mapTo(HashSet()) { it.uri }
        return sidecarVersions.lineSequence().any { '|' in it && it.substringBefore('|') !in uris }
    }

    /** What [parse] makes of [file], or null if it can't be read. */
    private suspend fun <T : Any> read(
        files: ListedSidecarFiles,
        file: ListedFile,
        parse: suspend (InputStream) -> T,
    ): T? = try {
        (files.open(file) ?: throw FileNotFoundException(file.uri)).use { parse(it) }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Throwable) {
        null
    }

    private suspend fun customMetadata(stream: InputStream): BookMetadata {
        val props = luaChunkLoader.loadTable(stream, CUSTOM_METADATA).get("custom_props") as? LuaTable
        fun text(key: String) = props?.get(key)?.takeUnless { it.isnil() }?.tojstring()
        return bookMetadata(text("title"), text("authors"), text("series"), text("series_index"))
    }

    private fun BookSidecar.metadata() = bookMetadata(title, authors, series, seriesIndex)

    private fun BookSidecar.reading() = ReadingState(
        progress = percentFinished?.toFloat()?.coerceIn(0f, 1f) ?: 0f,
        finished = status == "complete",
        pages = pages,
        rating = rating,
        highlights = highlights.map { StoredHighlight(it.text, it.note) },
    )

    private fun bookMetadata(title: String?, authors: String?, series: String?, seriesIndex: String?): BookMetadata {
        fun String?.text() = this?.trim()?.ifEmpty { null }
        return BookMetadata(
            title = title.text(),
            authors = authorList(authors),
            series = series.text(),
            seriesNumber = seriesIndex.text()?.toDoubleOrNull(),
        )
    }

    /** Null for bytes that aren't an image. */
    private fun saveCover(book: IndexedBook, cover: ListedFile, bytes: ByteArray): String? = runCatching {
        store.saveCover("${book.path}|${cover.name}", cover.size, cover.lastModified, bytes)
    }.getOrNull()
}
