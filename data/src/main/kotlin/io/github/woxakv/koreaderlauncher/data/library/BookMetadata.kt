package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.domain.library.libraryNameKey
import kotlinx.serialization.Serializable

/** What one source says about a book. */
@Serializable
data class BookMetadata(
    val title: String? = null,
    val authors: List<String> = emptyList(),
    val series: String? = null,
    val seriesNumber: Double? = null,
) {
    /** Fills the gaps from [fallback], but never with the number of a different series. */
    fun filledFrom(fallback: BookMetadata): BookMetadata {
        val sameSeries = series == null || fallback.series == null ||
            libraryNameKey(series) == libraryNameKey(fallback.series)
        return BookMetadata(
            title = title ?: fallback.title,
            authors = authors.ifEmpty { fallback.authors },
            series = series ?: fallback.series,
            seriesNumber = seriesNumber ?: fallback.seriesNumber.takeIf { sameSeries },
        )
    }

    /** These edits applied to [document], field by field, as KOReader applies custom metadata. */
    fun appliedAsEditsTo(document: BookMetadata): BookMetadata = BookMetadata(
        title = title ?: document.title,
        authors = authors.ifEmpty { document.authors },
        series = series ?: document.series,
        seriesNumber = seriesNumber ?: document.seriesNumber,
    )
}

/** How far KOReader's sidecar says a book has been read. */
@Serializable
data class ReadingState(
    /** From 0 to 1. */
    val progress: Float = 0f,
    val finished: Boolean = false,
    /** The sidecar's `doc_pages`. */
    val pages: Int? = null,
    /** The sidecar's `summary.rating`, 1 to 5. */
    val rating: Int? = null,
    /** Highlights from the sidecar's `annotations`. */
    val highlights: List<StoredHighlight> = emptyList(),
)

@Serializable
data class StoredHighlight(val text: String, val note: String? = null)

/** What KOReader says about a book, apart from when it was last opened. */
@Serializable
data class KoreaderDetails(
    /** From `custom_metadata.lua`: what the user edited in KOReader. */
    val custom: BookMetadata = BookMetadata(),
    /** From CoverBrowser's cache. */
    val cache: BookMetadata = BookMetadata(),
    /** From the sidecar's `doc_props`. */
    val sidecar: BookMetadata = BookMetadata(),
    /** From the same sidecar; empty without KOReader access. */
    val reading: ReadingState = ReadingState(),
    /** The cache's page count, which only fixed-layout books have. */
    val cachedPages: Int? = null,
    /** The name of a file in the covers folder. */
    val customCover: String? = null,
    /** Which versions of the sidecar folder's files were read. */
    val sidecarVersions: String = "",
)

/** The book's metadata: custom, then CoverBrowser's cache, then the sidecar, then the file. */
fun IndexedBook.metadata(): BookMetadata {
    val file = BookMetadata(title, authors, series, seriesNumber)
    return koreader.custom.appliedAsEditsTo(koreader.cache.filledFrom(koreader.sidecar.filledFrom(file)))
}
