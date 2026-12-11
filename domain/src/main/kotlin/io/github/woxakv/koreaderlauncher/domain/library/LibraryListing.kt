package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel

/** How the Library tab orders its books. */
enum class LibrarySort(val label: String) {
    TITLE("Title"),
    AUTHOR("Author"),
    LATEST_OPENED("Opened"),
    LATEST_ADDED("Added"),
    RATING("Rating"),
}

/**
 * The books of the Library tab: those whose title, authors or series match [query] (any case, accents
 * ignored; blank keeps every book), in [sort] order.
 */
fun listLibrary(books: List<LibraryBook>, query: String, sort: LibrarySort): List<LibraryBook> {
    val matching = searchByLabel(books, query) { book ->
        (listOf(book.displayTitle) + book.authors + listOfNotNull(book.series)).joinToString(" ")
    }
    val comparator: Comparator<LibraryBook> = when (sort) {
        LibrarySort.TITLE -> BY_TITLE
        LibrarySort.AUTHOR -> BY_AUTHOR
        LibrarySort.LATEST_OPENED -> compareByDescending<LibraryBook> { it.lastOpened }.then(BY_TITLE)
        LibrarySort.LATEST_ADDED -> compareByDescending<LibraryBook> { it.modified }.then(BY_TITLE)
        LibrarySort.RATING -> compareByDescending<LibraryBook> { it.rating ?: 0 }.then(BY_TITLE)
    }
    return matching.sortedWith(comparator)
}

/** The book's line under its title: authors, then series with its number. */
fun LibraryBook.subtitle(): String? {
    val seriesLine = series?.let { name -> seriesNumber?.let { "$name #${it.toString().removeSuffix(".0")}" } ?: name }
    return listOfNotNull(authors.joinToString(", ").ifBlank { null }, seriesLine).joinToString(" · ").ifBlank { null }
}
