package io.github.woxakv.koreaderlauncher.domain.library

import java.time.Instant

/** One passage the user highlighted, with the note they wrote beside it, if any. */
data class BookHighlight(val text: String, val note: String? = null)

/** Where a book is in its reading. */
enum class ReadingStatus { UNREAD, IN_PROGRESS, FINISHED }

/** One book of the Library. A null field is one nothing could tell us. */
data class LibraryBook(
    /** The device path, as KOReader writes it. Identifies the book. */
    val path: String,
    val contentUri: String,
    val title: String? = null,
    val lastOpened: Instant? = null,
    /** An image file of the cover, already scaled down for widgets. */
    val coverPath: String? = null,
    /** When the file was last modified, which is what "latest added" goes by, as in KOReader. */
    val modified: Instant? = null,
    /** How far KOReader says the book is read, from 0 to 1; 0 if it was never read. */
    val progress: Float = 0f,
    /** The user or KOReader marked the book as finished. */
    val finished: Boolean = false,
    /** As written; compare with [libraryNameKey]. */
    val authors: List<String> = emptyList(),
    /** As written; compare with [libraryNameKey]. */
    val series: String? = null,
    /** The place in [series], which may be fractional; null without one. */
    val seriesNumber: Double? = null,
    /** As KOReader last laid the book out, else as CoverBrowser counted a fixed-layout one. */
    val pageCount: Int? = null,
    /** The KOReader collections the book is in, as written. */
    val collections: List<String> = emptyList(),
    /** The folders the book is in below the Books folder, outermost first; empty when it is loose in it. */
    val folder: List<String> = emptyList(),
    /** KOReader's star rating, 1 to 5; null if the user gave none. */
    val rating: Int? = null,
    /** What the user highlighted in the book in KOReader, as many as the sidecar gave. */
    val highlights: List<BookHighlight> = emptyList(),
) {
    /** Where the book is in its reading: finished, started, or never read. */
    val readingStatus: ReadingStatus
        get() = when {
            finished -> ReadingStatus.FINISHED
            progress > 0f -> ReadingStatus.IN_PROGRESS
            else -> ReadingStatus.UNREAD
        }

    /** The title, or the filename without its extension. */
    val displayTitle: String
        get() = title ?: path.substringAfterLast('/').substringBeforeLast('.')
}

/** What breaks a tie between books, wherever they are ordered. */
internal val BY_TITLE: Comparator<LibraryBook> =
    compareBy<LibraryBook, String>(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }

private fun LibraryBook.firstAuthor() = authors.firstOrNull()?.takeIf { it.isNotBlank() }

/** First author as written, then series and number, then title; no author or no series comes last. */
internal val BY_AUTHOR: Comparator<LibraryBook> =
    compareBy<LibraryBook, String?>(nullsLast(String.CASE_INSENSITIVE_ORDER)) { it.firstAuthor() }
        .thenBy(nullsLast(String.CASE_INSENSITIVE_ORDER)) { it.series }
        .thenBy(nullsLast()) { it.seriesNumber }
        .then(BY_TITLE)
