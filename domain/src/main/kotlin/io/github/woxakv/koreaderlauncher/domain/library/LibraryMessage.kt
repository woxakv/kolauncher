package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.domain.repository.ALLOW_KOREADER_ACCESS
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/** What a Library widget says when it has nothing to show, and what tapping that does. */
data class LibraryMessage(val text: String, val tap: WidgetTap = WidgetTap.OpenSettings) {
    companion object {
        val NO_BOOKS_ACCESS =
            LibraryMessage("Allow access to your Books folder", WidgetTap.OpenAccess(StorageTarget.BOOKS))
        val NO_KOREADER_ACCESS =
            LibraryMessage(ALLOW_KOREADER_ACCESS, WidgetTap.OpenAccess(StorageTarget.KOREADER))

        /** For as long as the first scan hasn't found anything the widget could show. */
        val SCANNING = LibraryMessage("Scanning your Library")
        val NO_BOOKS = LibraryMessage("No books in your Library")

        /** The Library holds no book of a chosen series. */
        fun noBooksInSeries(series: String) = LibraryMessage("No books in $series")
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
