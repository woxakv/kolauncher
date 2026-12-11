package io.github.woxakv.koreaderlauncher.domain.receive

import io.github.woxakv.koreaderlauncher.domain.library.BookFormat
import java.io.InputStream

/** What the launcher may do in the Books folder. */
enum class BooksFolderAccess { NONE, READ_ONLY, WRITABLE }

/** The Books folder, for the one thing the launcher writes there: a book received from another app. */
interface BooksFolderWriter {
    suspend fun access(): BooksFolderAccess

    /** The names of the files directly in the Books folder. */
    suspend fun existingNames(): Set<String>

    /** Saves [input] as [name] in the Books folder; false if it could not be written, leaving no partial file. */
    suspend fun write(name: String, mimeType: String, input: InputStream): Boolean
}

sealed interface ReceiveResult {
    /** Saved as [name], which differs from the name offered when that one was taken. */
    data class Saved(val name: String) : ReceiveResult

    /** Not a format of the Library. */
    data object NotABook : ReceiveResult

    data object NoBooksFolder : ReceiveResult

    /** The Books folder was granted for reading only, so it has to be chosen again. */
    data object NeedsWriteAccess : ReceiveResult

    data object Failed : ReceiveResult
}

/**
 * Saves a book shared to the launcher into the Books folder: only a format of the Library, in the folder
 * itself, and never over a file of the same name (a number is added to the name instead).
 */
class ReceiveBookUseCase(private val books: BooksFolderWriter) {

    suspend operator fun invoke(offeredName: String, open: () -> InputStream?): ReceiveResult {
        val name = safeName(offeredName)
        val format = BookFormat.of(name) ?: return ReceiveResult.NotABook
        when (books.access()) {
            BooksFolderAccess.NONE -> return ReceiveResult.NoBooksFolder
            BooksFolderAccess.READ_ONLY -> return ReceiveResult.NeedsWriteAccess
            BooksFolderAccess.WRITABLE -> Unit
        }
        val chosen = uniqueName(name, books.existingNames())
        val input = open() ?: return ReceiveResult.Failed
        val written = input.use { books.write(chosen, format.mimeType, it) }
        return if (written) ReceiveResult.Saved(chosen) else ReceiveResult.Failed
    }

    internal companion object {
        /** Just the file name: no folders, and no characters a file name can't hold. */
        fun safeName(offered: String): String =
            offered.substringAfterLast('/').replace(Regex("[\\\\:*?\"<>|\\u0000-\\u001f]"), "_").trim().trimStart('.')

        /** [name], or "name (2).ext", "name (3).ext" and so on until none of [taken] is it. Case is ignored. */
        fun uniqueName(name: String, taken: Set<String>): String {
            val used = taken.map { it.lowercase() }.toSet()
            if (name.lowercase() !in used) return name
            val stem = name.substringBeforeLast('.', name)
            val extension = name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
            var number = 2
            while ("$stem ($number)$extension".lowercase() in used) number++
            return "$stem ($number)$extension"
        }
    }
}

/** Where another device on the same network can send a book to; [url] is what it opens in a browser. */
data class ReceiveEndpoint(val url: String, val others: List<String> = emptyList())

/**
 * A short-lived web page on the local network: a browser on another device opens [ReceiveEndpoint.url],
 * picks a file and it arrives like a shared book. It runs only between [start] and [stop].
 */
interface BookReceiveServer {
    /**
     * Starts listening. Each file sent goes to [onUpload] with its name and a way to read it, and the
     * [ReceiveResult] is shown to the sender. [onRequest] hears of every connection, whatever it asks for. Null when the device has no local network address.
     */
    fun start(
        onRequest: (from: String) -> Unit = {},
        onUpload: suspend (fileName: String, open: () -> InputStream) -> ReceiveResult,
    ): ReceiveEndpoint?

    fun stop()
}
