package io.github.woxakv.koreaderlauncher.domain.library

/**
 * The books of one series in reading order, and which of them to read now. [books] must already be
 * those of that series alone.
 */
class SeriesReadingOrder(books: List<LibraryBook>) {

    /** By series number, equal numbers by title; books without a number come last, by title. */
    val books: List<LibraryBook> = books.sortedWith(
        compareBy<LibraryBook, Double?>(nullsLast()) { it.seriesNumber }.then(BY_TITLE),
    )

    /**
     * The book being read: started and not finished, on hold included; the most recently opened if
     * several. With none, the first unfinished one. Null once every book is finished.
     */
    val current: LibraryBook?
        get() {
            val unfinished = books.filterNot { it.finished }
            // A book KOReader's history no longer holds has no time, and so counts as the oldest.
            val beingRead = unfinished.filter { it.progress > 0f }
                .sortedWith(compareByDescending { it.lastOpened })
            return beingRead.firstOrNull() ?: unfinished.firstOrNull()
        }
}
