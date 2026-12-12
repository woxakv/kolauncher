package io.github.woxakv.koreaderlauncher.domain.library

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant
import kotlin.math.ceil

/** One Next in series widget's own settings. The default is what a widget nobody configured shows. */
data class NextInSeriesSettings(
    /** The pinned series, as written; any spelling matches. Null is automatic. */
    val series: String? = null,
    /** Off draws only the details, across the whole widget. */
    val showCover: Boolean = true,
)

/** Everything a Next in series widget displays. */
sealed interface NextInSeriesView {
    data class Next(
        /** The book to read now; its series number is among the marks. */
        val book: ShelfBook,
        /** As that book writes it. */
        val series: String,
        val author: String?,
        /** The whole series number just before the book's, when the Library has no book with it. */
        val missingNumber: Int?,
    ) : NextInSeriesView

    /** Every book of the pinned series is finished. [book] is its last one, [series] as that writes it. */
    data class SeriesFinished(val book: ShelfBook, val series: String) : NextInSeriesView

    /** Nothing to show, and why. */
    data class Empty(val message: LibraryMessage) : NextInSeriesView
}

/**
 * What does a Next in series widget show: the book to read now ([SeriesReadingOrder.current]) in its
 * pinned series, or else in the series of the most recently opened series book. Automatically, a
 * finished series is passed over for the next most recently opened one with something unfinished.
 */
class GetNextInSeriesUseCase(private val library: LibraryRepository) {

    operator fun invoke(settings: NextInSeriesSettings): Flow<NextInSeriesView> =
        combine(library.books, library.status) { books, status -> view(books, status, settings) }
            .distinctUntilChanged()

    private fun view(
        books: List<LibraryBook>,
        status: LibraryStatus,
        settings: NextInSeriesSettings,
    ): NextInSeriesView {
        unavailableLibraryMessage(status, books)?.let { return NextInSeriesView.Empty(it) }
        val series = books.filter { it.series != null }.groupBy { libraryNameKey(it.series!!) }
        val pinned = settings.series ?: return automatic(series, status)
        return pinned(pinned, series[libraryNameKey(pinned)], status)
    }

    /** [ofSeries] are the books of the series pinned as [name], null if the Library has none. */
    private fun pinned(name: String, ofSeries: List<LibraryBook>?, status: LibraryStatus): NextInSeriesView {
        if (ofSeries == null) return nothing(LibraryMessage.noBooksInSeries(name), status)
        val order = SeriesReadingOrder(ofSeries)
        order.current?.let { return next(it, ofSeries) }
        // The unfinished rest of the series may not have been found yet.
        if (!status.scanned) return NextInSeriesView.Empty(LibraryMessage.SCANNING)
        val last = order.books.last()
        return NextInSeriesView.SeriesFinished(last.toShelfBook(), last.series!!)
    }

    private fun automatic(series: Map<String, List<LibraryBook>>, status: LibraryStatus): NextInSeriesView {
        val opened = series.entries
            .mapNotNull { (key, ofSeries) ->
                ofSeries.mapNotNull { it.lastOpened }.maxOrNull()?.let { Candidate(key, it, ofSeries) }
            }
            .sortedWith(MOST_RECENTLY_OPENED)
        opened.forEach { candidate ->
            SeriesReadingOrder(candidate.books).current?.let { return next(it, candidate.books) }
        }
        val message = when {
            series.isEmpty() -> "No series found"
            series.values.all { SeriesReadingOrder(it).current == null } -> "All series finished"
            opened.isEmpty() -> "No series opened yet"
            // Every opened one is finished, but another waits to be started.
            else -> "No unfinished series opened"
        }
        return nothing(LibraryMessage(message), status)
    }

    /** [message], unless the first scan may still find something to show. */
    private fun nothing(message: LibraryMessage, status: LibraryStatus) =
        NextInSeriesView.Empty(if (status.scanned) message else LibraryMessage.SCANNING)

    private fun next(book: LibraryBook, ofItsSeries: List<LibraryBook>) =
        NextInSeriesView.Next(
            book = book.toShelfBook(),
            series = book.series!!,
            author = book.authors.joinToString().ifEmpty { null },
            missingNumber = missingBefore(book, ofItsSeries),
        )

    /** A series starts at 1, and a fractional number such as 1.5 is never itself expected. */
    private fun missingBefore(book: LibraryBook, ofItsSeries: List<LibraryBook>): Int? {
        val previous = ceil(book.seriesNumber ?: return null).toInt() - 1
        return previous.takeIf { it >= 1 && ofItsSeries.none { other -> other.seriesNumber == it.toDouble() } }
    }

    private class Candidate(val key: String, val lastOpened: Instant, val books: List<LibraryBook>)

    private companion object {
        /** Series opened at the same moment go by name, so that the choice never flickers. */
        val MOST_RECENTLY_OPENED = compareByDescending<Candidate> { it.lastOpened }.thenBy { it.key }
    }
}
