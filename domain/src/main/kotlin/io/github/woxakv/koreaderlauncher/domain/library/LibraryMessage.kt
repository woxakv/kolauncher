package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/** What a Library widget says when it has nothing to show, and what tapping that does. */
data class LibraryMessage(val notice: Notice, val tap: WidgetTap = WidgetTap.OpenSettings) {
    companion object {
        val NO_BOOKS_ACCESS =
            LibraryMessage(Notice.AllowBooksAccess, WidgetTap.OpenAccess(StorageTarget.BOOKS))
        val NO_KOREADER_ACCESS =
            LibraryMessage(Notice.AllowKoreaderAccess, WidgetTap.OpenAccess(StorageTarget.KOREADER))

        /** For as long as the first scan hasn't found anything the widget could show. */
        val SCANNING = LibraryMessage(Notice.ScanningLibrary)
        val NO_BOOKS = LibraryMessage(Notice.EmptyLibrary)

        /** The Library holds no book of a chosen series. */
        fun noBooksInSeries(series: String) = LibraryMessage(Notice.NoBooksInSeries(series))
    }
}

/**
 * Why no Library widget can show anything, whatever its settings; null if there are books to choose
 * from. Missing access wins over books indexed earlier.
 */
fun unavailableLibraryMessage(status: LibraryStatus, books: List<LibraryBook>): LibraryMessage? = when {
    !status.booksAccess -> LibraryMessage.NO_BOOKS_ACCESS
    !status.koreaderAccess -> LibraryMessage.NO_KOREADER_ACCESS
    books.isNotEmpty() -> null
    status.scanned -> LibraryMessage.NO_BOOKS
    else -> LibraryMessage.SCANNING
}
