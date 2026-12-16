package io.github.woxakv.koreaderlauncher.domain.library

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Rows by columns of covers: 1 to 8 rows, 1 to 8 columns. */
data class BookshelfLayout(val rows: Int, val columns: Int) {
    val slots: Int get() = rows * columns

    /**
     * The rows and columns that still fit when each cover is drawn [size] times larger: about
     * `1 / shelfScale` as many in each direction, never fewer than one.
     */
    fun fitting(size: CoverSizeChoice) = BookshelfLayout(
        rows = Math.round(rows / size.shelfScale).coerceAtLeast(1),
        columns = Math.round(columns / size.shelfScale).coerceAtLeast(1),
    )

    /** This layout held within the limits. */
    fun coerced() = BookshelfLayout(rows.coerceIn(MIN_ROWS, MAX_ROWS), columns.coerceIn(MIN_COLUMNS, MAX_COLUMNS))

    companion object {
        const val MIN_ROWS = 1
        const val MAX_ROWS = 8
        const val MIN_COLUMNS = 1
        const val MAX_COLUMNS = 8
        val DEFAULT = BookshelfLayout(rows = 1, columns = 4)
    }
}

/** A title above the books: words as they are, or the name of an order, said by the UI layer. */
sealed interface ShelfHeading {
    data class Words(val text: String) : ShelfHeading
    data class ForOrder(val order: BookshelfOrder) : ShelfHeading
}

/** Which books come first. */
enum class BookshelfOrder {
    /** Books never opened appear only on a filtered shelf, after the opened ones, latest added first. */
    LATEST_OPENED,

    /** Every book, by when its file was last modified. */
    LATEST_ADDED,

    /**
     * Left to right as the series reads. A shelf first shows the books from
     * [SeriesReadingOrder.current] on; sets then run from the first book, every set full (the last is moved in to keep it full, so it may
     * repeat a book). Needs a series filter.
     */
    SERIES_NUMBER,

    /** Every book, A to Z by title, ignoring case. */
    TITLE,

    /** Every book, best rated first, then A to Z by title; books without a rating last. */
    RATING,

    /** Every book, by first author A to Z, then series and number, then title; books without an author last. */
    AUTHOR,
}

/** Which books by reading status a Bookshelf keeps. */
enum class StatusFilter(val keeps: Set<ReadingStatus>) {
    ALL(ReadingStatus.entries.toSet()),
    UNREAD(setOf(ReadingStatus.UNREAD)),
    IN_PROGRESS(setOf(ReadingStatus.IN_PROGRESS)),
    FINISHED(setOf(ReadingStatus.FINISHED)),
}

/** The one author or series a Bookshelf is limited to. [name] is as written; any spelling matches. */
sealed interface BookshelfFilter {
    val name: String

    /** What the filter is called to the user, such as in a heading. */
    val label: String get() = name

    data class Author(override val name: String) : BookshelfFilter

    data class Series(override val name: String) : BookshelfFilter

    /** A KOReader collection, such as Favorites. */
    data class Collection(override val name: String) : BookshelfFilter

    /** A folder of the Books folder and everything below it; [name] is its path from there, such as `Fiction/Sci-fi`. */
    data class Folder(override val name: String) : BookshelfFilter {
        override val label: String get() = name.substringAfterLast('/')
    }
}

/** How large the bar of sets under the covers is drawn; [scale] is relative to [SMALL]. */
enum class SetBarSize(val scale: Float) { SMALL(1f), MEDIUM(1.4f), BIG(1.8f) }

/** One Bookshelf widget's own settings. The defaults are what a widget nobody configured shows. */
data class BookshelfSettings(
    val layout: BookshelfLayout = BookshelfLayout.DEFAULT,
    val order: BookshelfOrder = BookshelfOrder.LATEST_OPENED,
    val hideFinished: Boolean = false,
    val status: StatusFilter = StatusFilter.ALL,
    /** Books rated less than this many stars are left out; 0 keeps every book, rated or not. */
    val minRating: Int = 0,
    val filter: BookshelfFilter? = null,
    /** A title above the books: [headingText] if one was typed, otherwise [defaultHeading]. */
    val showHeading: Boolean = false,
    /** What the user typed to replace [defaultHeading]; blank keeps the default. */
    val headingText: String = "",
    /** The bar of sets under the covers; without it the covers use the full height and the set cannot be changed. */
    val showSetBar: Boolean = true,
    val setBarSize: SetBarSize = SetBarSize.SMALL,
    /** A larger size shows fewer covers: [layout] is then the most the shelf holds. See [shownLayout]. */
    val coverSize: CoverSizeChoice = CoverSizeChoice.AUTO,
    /** None shows books; anything else shows Stacks of the books the filter and status keep. */
    val groupBy: GroupBy = GroupBy.NONE,
) {
    companion object {
        /** The longest title that can be typed. */
        const val MAX_HEADING_LENGTH = 40
    }

    /** The rows and columns the shelf actually draws, and the number of books in one set. */
    val shownLayout: BookshelfLayout get() = layout.fitting(coverSize)

    /** The order actually used: one the filter doesn't allow falls back to the default. */
    private val effectiveOrder: BookshelfOrder get() = order.takeIf { it in orders } ?: BookshelfSettings().order

    /** The title shown when none was typed: the filter's name, otherwise the order, such as "Latest added". */
    val defaultHeading: ShelfHeading get() = filter?.let { ShelfHeading.Words(it.label) } ?: ShelfHeading.ForOrder(effectiveOrder)

    /** The title above the books, or null when it is off. */
    val heading: ShelfHeading?
        get() = when {
            !showHeading -> null
            headingText.isBlank() -> defaultHeading
            else -> ShelfHeading.Words(headingText.trim())
        }

    /** The orders on offer with this filter. */
    val orders: List<BookshelfOrder>
        get() = BookshelfOrder.entries.filter { it != BookshelfOrder.SERIES_NUMBER || filter is BookshelfFilter.Series }

    /** These settings once [filter] is chosen: a series preselects its number order. */
    fun withFilter(filter: BookshelfFilter?): BookshelfSettings {
        val chosen = copy(filter = filter)
        return when {
            filter is BookshelfFilter.Series -> chosen.copy(order = BookshelfOrder.SERIES_NUMBER)
            order in chosen.orders -> chosen
            else -> chosen.copy(order = BookshelfSettings().order)
        }
    }
}

/** What is marked on a cover. A null field has no mark. */
data class CoverMarks(
    /** Shown as a check mark, in place of the progress bar. */
    val finished: Boolean = false,
    /** What the progress bar shows, from 0 to 1. */
    val progress: Float = 0f,
    val pageCount: Int? = null,
    val seriesNumber: Double? = null,
)

data class ShelfBook(
    val title: String,
    val coverPath: String?,
    val tap: WidgetTap,
    val marks: CoverMarks = CoverMarks(),
)

/** A Stack of books on a Bookshelf: its name, how many books, the few covers on top and what tapping it opens. */
data class ShelfStack(
    val name: StackName,
    val count: Int,
    val covers: List<ShelfBook>,
    val tap: WidgetTap,
)

/** How a Library widget shows this book. */
internal fun LibraryBook.toShelfBook() = ShelfBook(
    title = displayTitle,
    coverPath = coverPath,
    tap = WidgetTap.OpenBook(path, contentUri),
    marks = CoverMarks(finished, progress, pageCount, seriesNumber),
)

/** Everything a Bookshelf widget displays. */
sealed interface BookshelfView {
    /**
     * Between one book and as many as the layout has slots; the other slots stay empty. This is
     * set number [set] of [totalSets], from 0, once held within what the Library has. Next and
     * previous wrap: [nextSet] of the last set is the first, [previousSet] of the first is the last.
     */
    data class Books(
        val books: List<ShelfBook>,
        val heading: ShelfHeading? = null,
        val set: Int = 0,
        val totalSets: Int = 1,
    ) : BookshelfView {
        /** Whether there is more than one set to go through. */
        val hasSets: Boolean get() = totalSets > 1
        val previousSet: Int get() = if (set <= 0) totalSets - 1 else set - 1
        val nextSet: Int get() = if (set >= totalSets - 1) 0 else set + 1
    }

    /** Stacks of books, A to Z, as many as the layout has slots; the other slots stay empty. Sets work as for [Books]. */
    data class Stacks(
        val stacks: List<ShelfStack>,
        val heading: ShelfHeading? = null,
        val set: Int = 0,
        val totalSets: Int = 1,
    ) : BookshelfView {
        val hasSets: Boolean get() = totalSets > 1
        val previousSet: Int get() = if (set <= 0) totalSets - 1 else set - 1
        val nextSet: Int get() = if (set >= totalSets - 1) 0 else set + 1
    }

    /** Nothing to show, and why. */
    data class Empty(val message: LibraryMessage) : BookshelfView
}

/** One set of a Bookshelf's books, and how many sets there are. */
private data class Shelf(val books: List<LibraryBook>, val set: Int, val totalSets: Int)

/** The books in a shelf's order, the index of the book a shelf first shows, and whether every set is kept full. */
private class InOrder(val books: List<LibraryBook>, val start: Int = 0, val fullSets: Boolean = false)

/**
 * What does this Bookshelf show: books of the Library, chosen and ordered by its settings. They are
 * cut into sets of as many as it has slots; [invoke] shows set number `set`, from 0, or the first set to show when it is null.
 */
class GetBookshelfUseCase(private val library: LibraryRepository) {

    operator fun invoke(settings: BookshelfSettings, set: Int? = null): Flow<BookshelfView> =
        combine(library.books, library.status) { books, status -> view(books, status, settings, set) }
            .distinctUntilChanged()

    private fun view(
        books: List<LibraryBook>,
        status: LibraryStatus,
        settings: BookshelfSettings,
        set: Int?,
    ): BookshelfView {
        unavailableLibraryMessage(status, books)?.let { return BookshelfView.Empty(it) }
        val byFilter = settings.filter?.let { filter -> books.filter { filter.matches(it) } } ?: books
        // A series reads in order, so leaving books out would hide its current book.
        val matching = if (settings.order == BookshelfOrder.SERIES_NUMBER) byFilter else byFilter.filter { it.passes(settings) }
        if (settings.groupBy != GroupBy.NONE) return stacksView(matching, byFilter, status, settings, set)
        val shelf = choose(matching, settings, set)
        if (shelf.books.isEmpty()) return BookshelfView.Empty(whyEmpty(byFilter, matching, status, settings))
        return BookshelfView.Books(
            books = shelf.books.map { it.toShelfBook() },
            heading = settings.heading,
            set = shelf.set,
            totalSets = shelf.totalSets,
        )
    }

    private fun stacksView(
        matching: List<LibraryBook>,
        byFilter: List<LibraryBook>,
        status: LibraryStatus,
        settings: BookshelfSettings,
        set: Int?,
    ): BookshelfView {
        val wanted = if (settings.hideFinished) matching.filterNot { it.finished } else matching
        // The covers on a Stack follow the Order; the Stacks themselves are A to Z.
        val stacks = LibraryStacks.stacks(ordered(wanted, settings).books, settings.groupBy)
        if (stacks.isEmpty()) return BookshelfView.Empty(whyEmpty(byFilter, matching, status, settings))
        val slots = settings.shownLayout.slots
        val totalSets = ceilDiv(stacks.size, slots).coerceAtLeast(1)
        val shown = (set ?: 0).coerceIn(0, totalSets - 1)
        return BookshelfView.Stacks(
            stacks = stacks.drop(shown * slots).take(slots).map {
                ShelfStack(it.name, it.count, it.covers.map { book -> book.toShelfBook() }, WidgetTap.OpenStack(settings.groupBy, it.key))
            },
            heading = settings.heading,
            set = shown,
            totalSets = totalSets,
        )
    }

    private fun ordered(wanted: List<LibraryBook>, settings: BookshelfSettings): InOrder {
        val order = settings.order.takeIf { it in settings.orders } ?: BookshelfSettings().order
        return when (order) {
            BookshelfOrder.LATEST_OPENED -> InOrder(latestOpened(wanted, filtered = settings.filter != null))
            BookshelfOrder.LATEST_ADDED -> InOrder(wanted.sortedWith(LATEST_ADDED))
            BookshelfOrder.TITLE -> InOrder(wanted.sortedWith(BY_TITLE))
            BookshelfOrder.AUTHOR -> InOrder(wanted.sortedWith(BY_AUTHOR))
            BookshelfOrder.RATING -> InOrder(wanted.sortedWith(BY_RATING))
            BookshelfOrder.SERIES_NUMBER -> seriesInOrder(wanted, settings.hideFinished, settings.shownLayout.slots)
        }
    }

    /** Set number [set] of the books of [matching], in the shelf's order. */
    private fun choose(matching: List<LibraryBook>, settings: BookshelfSettings, set: Int? = null): Shelf {
        val wanted = if (settings.hideFinished) matching.filterNot { it.finished } else matching
        val slots = settings.shownLayout.slots
        val ordered = if (settings.order.takeIf { it in settings.orders } == BookshelfOrder.SERIES_NUMBER) {
            seriesInOrder(matching, settings.hideFinished, slots)
        } else {
            ordered(wanted, settings)
        }
        val size = ordered.books.size
        val totalSets = ceilDiv(size, slots).coerceAtLeast(1)
        val last = (size - slots).coerceAtLeast(0)
        if (set == null && ordered.fullSets) {
            // A series first shows the window that starts at its current book, and counts as the
            // set that window begins in.
            val first = ordered.start.coerceAtMost(last)
            return Shelf(ordered.books.drop(first).take(slots), (first / slots).coerceAtMost(totalSets - 1), totalSets)
        }
        val shown = (set ?: 0).coerceIn(0, totalSets - 1)
        val from = shown * slots
        // A series keeps every set full: the last is moved in, so it may repeat a book.
        val first = if (ordered.fullSets) from.coerceAtMost(last) else from
        return Shelf(ordered.books.drop(first).take(slots), shown, totalSets)
    }

    private fun ceilDiv(n: Int, d: Int) = if (n <= 0) 0 else (n + d - 1) / d

    private fun latestOpened(books: List<LibraryBook>, filtered: Boolean): List<LibraryBook> {
        val (opened, unopened) = books.partition { it.lastOpened != null }
        val rest = if (filtered) unopened.sortedWith(LATEST_ADDED) else emptyList()
        return opened.sortedWith(LATEST_OPENED) + rest
    }

    /** Why none of the Library's books is on the shelf; [matching] are those its filter keeps. */
    private fun whyEmpty(
        byFilter: List<LibraryBook>,
        matching: List<LibraryBook>,
        status: LibraryStatus,
        settings: BookshelfSettings,
    ): LibraryMessage {
        if (!status.scanned) return LibraryMessage.SCANNING
        val filter = settings.filter
        return when {
            byFilter.isEmpty() && filter is BookshelfFilter.Author -> LibraryMessage(Notice.NoBooksByAuthor(filter.name))
            byFilter.isEmpty() && filter is BookshelfFilter.Series -> LibraryMessage.noBooksInSeries(filter.name)
            byFilter.isEmpty() && filter is BookshelfFilter.Collection ->
                LibraryMessage(Notice.NoBooksInCollection(filter.name))
            byFilter.isEmpty() && filter is BookshelfFilter.Folder -> LibraryMessage(Notice.NoBooksInFolder(filter.label))
            matching.isEmpty() && (settings.status != StatusFilter.ALL || settings.minRating > 0) ->
                LibraryMessage(Notice.NoBooksMatch)
            settings.hideFinished && choose(matching, settings.copy(hideFinished = false)).books.isNotEmpty() ->
                LibraryMessage(Notice.NoUnfinishedBooks)
            // Only an unfiltered latest opened shelf leaves books out for any other reason.
            else -> LibraryMessage(Notice.NoBooksOpened)
        }
    }

    /** The series in reading order, the index of its current book, and sets of full slots. */
    private fun seriesInOrder(books: List<LibraryBook>, hideFinished: Boolean, slots: Int): InOrder {
        val series = SeriesReadingOrder(books)
        val shelf = if (hideFinished) series.books.filterNot { it.finished } else series.books
        // A finished series has no current book: show its end.
        val current = series.current?.let(shelf::indexOf) ?: shelf.size
        return InOrder(shelf, current.coerceAtMost(shelf.size - 1).coerceAtLeast(0), fullSets = true)
    }

    private fun LibraryBook.passes(settings: BookshelfSettings) =
        readingStatus in settings.status.keeps && (rating ?: 0) >= settings.minRating

    private fun BookshelfFilter.matches(book: LibraryBook): Boolean {
        if (this is BookshelfFilter.Folder) {
            val path = name.split('/')
            return book.folder.size >= path.size && book.folder.take(path.size) == path
        }
        val key = libraryNameKey(name)
        val names = when (this) {
            is BookshelfFilter.Author -> book.authors
            is BookshelfFilter.Series -> listOfNotNull(book.series)
            is BookshelfFilter.Collection -> book.collections
            is BookshelfFilter.Folder -> emptyList()
        }
        return names.any { libraryNameKey(it) == key }
    }

    private companion object {
        val LATEST_OPENED = compareByDescending<LibraryBook> { it.lastOpened }.then(BY_TITLE)
        val BY_RATING = compareByDescending<LibraryBook> { it.rating ?: 0 }.then(BY_TITLE)
        val LATEST_ADDED = compareByDescending<LibraryBook> { it.modified }.then(BY_TITLE)
    }
}
