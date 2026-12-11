package io.github.woxakv.koreaderlauncher.data.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_HEIGHT
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_WIDTH
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Raise this when what is read from a book file changes, so every book is read again. Fields added to
 * [IndexedBook] need a default.
 */
private const val INDEX_VERSION = 3

/** One book as last indexed. [size] and [modified] say which version of the file was read. */
@Serializable
data class IndexedBook(
    val path: String,
    val uri: String,
    val size: Long,
    val modified: Long,
    /** False while the file couldn't be opened, so that it is tried again. */
    val detailsRead: Boolean,
    val title: String? = null,
    /** The name of a file in the covers folder. */
    val cover: String? = null,
    /** Epoch seconds. */
    val lastOpened: Long? = null,
    /** Names of the KOReader collections the book is in; read with the history. */
    val collections: List<String> = emptyList(),
    /** [title], [cover] and these three are what the book file itself says. */
    val authors: List<String> = emptyList(),
    val series: String? = null,
    val seriesNumber: Double? = null,
    /** What KOReader says about the book, which wins over the file. */
    val koreader: KoreaderDetails = KoreaderDetails(),
)

@Serializable
private data class IndexFile(
    val version: Int,
    val books: List<IndexedBook>,
    /** A whole scan has finished. */
    val scanned: Boolean = false,
)

/** The Library index and its scaled-down covers, kept in [directory] in the app's private storage. */
class LibraryIndexStore(private val directory: File) {

    private val indexFile get() = File(directory, "index.json")
    private val coversDirectory get() = File(directory, "covers")
    private val json = Json { ignoreUnknownKeys = true }
    private val unwritten: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Empty if there is no index yet, or it is unreadable or of another version. */
    fun read(): List<IndexedBook> = indexOfThisVersion()?.books.orEmpty()

    /** Whether the index [read] gives is that of a whole scan. */
    fun readScanned(): Boolean = indexOfThisVersion()?.scanned == true

    private fun indexOfThisVersion(): IndexFile? = runCatching {
        json.decodeFromString<IndexFile>(indexFile.readText()).takeIf { it.version == INDEX_VERSION }
    }.getOrNull()

    /** Replaces the index. */
    fun write(books: List<IndexedBook>, scanned: Boolean) {
        directory.mkdirs()
        val temporary = File(directory, "index.json.tmp")
        temporary.writeText(json.encodeToString(IndexFile(INDEX_VERSION, books, scanned)))
        if (!temporary.renameTo(indexFile)) throw IOException("Can't replace ${indexFile.path}")
        books.forEach { book -> listOfNotNull(book.cover, book.koreader.customCover).forEach(unwritten::remove) }
    }

    /** Covers saved but not yet written into the index stay, whoever else is cleaning up. */
    fun deleteCoversNotIn(books: List<IndexedBook>) {
        val kept = books.flatMapTo(HashSet()) { listOfNotNull(it.cover, it.koreader.customCover) }
        kept += unwritten
        coversDirectory.listFiles()?.filterNot { it.name in kept }?.forEach { it.delete() }
    }

    /** A file of its own beside the index, such as the copy of a KOReader database. */
    fun workFile(name: String): File {
        directory.mkdirs()
        return File(directory, name)
    }

    fun coverPath(name: String): String = File(coversDirectory, name).path

    /**
     * Saves [imageBytes] as a small cover and returns its name, or null if they aren't an image.
     * The name changes with the book's version, so a changed cover is a changed path.
     */
    fun saveCover(bookPath: String, size: Long, modified: Long, imageBytes: ByteArray): String? {
        val cover = scaledDown(imageBytes) ?: return null
        val identity = "$bookPath|$size|$modified".toByteArray()
        val name = MessageDigest.getInstance("MD5").digest(identity).joinToString("") { "%02x".format(it) } + ".jpg"
        coversDirectory.mkdirs()
        unwritten += name
        File(coversDirectory, name).outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return name
    }

    private fun scaledDown(imageBytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Subsample while decoding, so a full-page cover never takes its full size in memory.
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= COVER_MAX_WIDTH && bounds.outHeight / (sample * 2) >= COVER_MAX_HEIGHT) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options) ?: return null

        val scale = min(COVER_MAX_WIDTH.toFloat() / decoded.width, COVER_MAX_HEIGHT.toFloat() / decoded.height)
        if (scale >= 1f) return decoded
        return Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    }
}
