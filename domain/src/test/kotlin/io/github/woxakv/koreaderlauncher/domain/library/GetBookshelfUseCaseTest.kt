package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GetBookshelfUseCaseTest {

    private companion object {
        val READY = LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true)
    }

    private class FakeLibraryRepository(vararg books: LibraryBook) : LibraryRepository {
        val state = MutableStateFlow(books.toList())
        override val books: Flow<List<LibraryBook>> = state
        val statusState = MutableStateFlow(READY)
        override val status: Flow<LibraryStatus> = statusState
        override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
        override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
    }

    private fun book(
        name: String,
        openedAt: Long? = null,
        title: String? = name,
        coverPath: String? = null,
        modifiedAt: Long? = null,
        finished: Boolean = false,
        folder: List<String> = emptyList(),
        series: String? = null,
    ) = LibraryBook(
        folder = folder,
        series = series,
        path = "/storage/emulated/0/Books/$name.epub",
        contentUri = "content://books/$name",
        title = title,
        lastOpened = openedAt?.let(Instant::ofEpochSecond),
        coverPath = coverPath,
        modified = modifiedAt?.let(Instant::ofEpochSecond),
        finished = finished,
    )

    private suspend fun shelf(
        vararg books: LibraryBook,
        settings: BookshelfSettings = BookshelfSettings(),
    ): BookshelfView = GetBookshelfUseCase(FakeLibraryRepository(*books))(settings).first()

    private fun BookshelfView.titles() = (this as BookshelfView.Books).books.map { it.title }

    @Test
    fun `a Bookshelf grouped by series shows Stacks A to Z, their covers following the Order, and tapping one opens it`() = runTest {
        val view = shelf(
            book("old", 10, series = "Zeta"),
            book("new", 90, series = "Zeta"),
            book("mid", 50, series = "Alpha"),
            settings = BookshelfSettings(groupBy = GroupBy.SERIES),
        ) as BookshelfView.Stacks

        assertEquals(listOf(StackName.Named("Alpha"), StackName.Named("Zeta")), view.stacks.map { it.name })
        assertEquals(listOf(1, 2), view.stacks.map { it.count })
        assertEquals(listOf("new", "old"), view.stacks.last().covers.map { it.title })
        assertEquals(WidgetTap.OpenStack(GroupBy.SERIES, libraryNameKey("Zeta")), view.stacks.last().tap)
    }

    @Test
    fun `Stacks are made from the books the filter and status keep, and split into sets by the slots`() = runTest {
        val books = (1..5).map { book("b$it", it.toLong(), series = "S$it", folder = listOf(if (it <= 3) "Keep" else "Skip")) }.toTypedArray()
        val view = shelf(
            *books,
            settings = BookshelfSettings(
                layout = BookshelfLayout(1, 2),
                groupBy = GroupBy.SERIES,
                filter = BookshelfFilter.Folder("Keep"),
            ),
        ) as BookshelfView.Stacks

        assertEquals(listOf(StackName.Named("S1"), StackName.Named("S2")), view.stacks.map { it.name })
        assertEquals(2, view.totalSets)
    }

    @Test
    fun `a Folder filter keeps the books in that folder and below it, not a similarly named one`() = runTest {
        val view = shelf(
            book("Top", 10, folder = listOf("Fiction")),
            book("Deep", 20, folder = listOf("Fiction", "Sci-fi")),
            book("Other", 30, folder = listOf("Fiction2")),
            book("Loose", 40),
            settings = BookshelfSettings(filter = BookshelfFilter.Folder("Fiction")),
        )

        assertEquals(listOf("Deep", "Top"), view.titles())
    }

    @Test
    fun `a nested Folder filter keeps only that subfolder`() = runTest {
        val view = shelf(
            book("Top", 10, folder = listOf("Fiction")),
            book("Deep", 20, folder = listOf("Fiction", "Sci-fi")),
            settings = BookshelfSettings(filter = BookshelfFilter.Folder("Fiction/Sci-fi")),
        )

        assertEquals(listOf("Deep"), view.titles())
    }

    @Test
    fun `an empty Folder filter says so, and its heading is the folder's own name`() = runTest {
        val view = shelf(book("A", 10), settings = BookshelfSettings(filter = BookshelfFilter.Folder("Gone")))

        assertEquals(LibraryMessage(Notice.NoBooksInFolder("Gone")), (view as BookshelfView.Empty).message)
        assertEquals(ShelfHeading.Words("Sci-fi"), BookshelfSettings(filter = BookshelfFilter.Folder("Fiction/Sci-fi")).defaultHeading)
    }

    @Test
    fun `shows the four most recently opened books, newest first`() = runTest {
        val view = shelf(book("B", 20), book("E", 50), book("A", 10), book("D", 40), book("C", 30))

        assertEquals(listOf("E", "D", "C", "B"), view.titles())
    }

    @Test
    fun `leaves out books never opened`() = runTest {
        assertEquals(listOf("Read"), shelf(book("Unread", null), book("Read", 10)).titles())
    }

    @Test
    fun `orders books opened at the same time by title, ignoring case`() = runTest {
        val view = shelf(book("cedar", 10), book("Birch", 10), book("alder", 10))

        assertEquals(listOf("alder", "Birch", "cedar"), view.titles())
    }

    @Test
    fun `a book without a title shows its filename, without the extension`() = runTest {
        assertEquals(listOf("Dune v1.2"), shelf(book("Dune v1.2", 10, title = null)).titles())
    }

    @Test
    fun `tapping a book opens that book, and its cover is passed on`() = runTest {
        val view = shelf(book("A", 10, coverPath = "/covers/a.jpg"), book("B", 5)) as BookshelfView.Books

        assertEquals(
            listOf(
                ShelfBook("A", "/covers/a.jpg", WidgetTap.OpenBook("/storage/emulated/0/Books/A.epub", "content://books/A")),
                ShelfBook("B", null, WidgetTap.OpenBook("/storage/emulated/0/Books/B.epub", "content://books/B")),
            ),
            view.books,
        )
    }

    @Test
    fun `a book never given a sidecar has an empty progress bar and no page or series mark`() = runTest {
        assertEquals(CoverMarks(finished = false, progress = 0f, pageCount = null, seriesNumber = null), marksOf(book("A", 10)))
    }

    @Test
    fun `a cover carries how far the book is read, its page count and its series number`() = runTest {
        val read = book("A", 10).copy(progress = 0.42f, pageCount = 751, seriesNumber = 1.5)

        assertEquals(CoverMarks(finished = false, progress = 0.42f, pageCount = 751, seriesNumber = 1.5), marksOf(read))
    }

    @Test
    fun `a finished book is marked finished`() = runTest {
        assertTrue(marksOf(book("A", 10).copy(finished = true, progress = 1f)).finished)
    }

    private suspend fun marksOf(book: LibraryBook) = (shelf(book) as BookshelfView.Books).books.single().marks

    @Test
    fun `says there is nothing to show when no book was opened`() = runTest {
        assertEquals(message(Notice.NoBooksOpened), shelf(book("Unread", null)))
    }

    @Test
    fun `a widget nobody configured shows 1x4, latest opened, finished books included`() = runTest {
        assertEquals(
            BookshelfSettings(BookshelfLayout(1, 4), BookshelfOrder.LATEST_OPENED, hideFinished = false),
            BookshelfSettings(),
        )
        assertEquals(listOf("Done", "Reading"), shelf(book("Done", 20, finished = true), book("Reading", 10)).titles())
    }

    @Test
    fun `hiding finished books fills the slots with the next ones, in either order`() = runTest {
        val books = arrayOf(
            book("Done", openedAt = 50, modifiedAt = 50, finished = true),
            book("A", openedAt = 40, modifiedAt = 10),
            book("B", openedAt = 30, modifiedAt = 20),
            book("C", openedAt = 20, modifiedAt = 30),
            book("D", openedAt = 10, modifiedAt = 40),
        )

        val opened = shelf(*books, settings = BookshelfSettings(hideFinished = true))
        val added = shelf(
            *books,
            settings = BookshelfSettings(order = BookshelfOrder.LATEST_ADDED, hideFinished = true),
        )

        assertEquals(listOf("A", "B", "C", "D"), opened.titles())
        assertEquals(listOf("D", "C", "B", "A"), added.titles())
    }

    @Test
    fun `layouts from 1x1 to 8x8 take as many books as they have slots`() = runTest {
        val books = Array(40) { book("$it", openedAt = 100L - it) }

        val shown = listOf(1 to 1, 1 to 4, 2 to 2, 2 to 4, 3 to 5, 4 to 8, 8 to 8).associateWith { (rows, columns) ->
            shelf(*books, settings = BookshelfSettings(layout = BookshelfLayout(rows, columns))).titles().size
        }

        assertEquals(
            mapOf(1 to 1 to 1, 1 to 4 to 4, 2 to 2 to 4, 2 to 4 to 8, 3 to 5 to 15, 4 to 8 to 32, 8 to 8 to 40),
            shown,
        )
    }

    @Test
    fun `a larger cover size fits fewer covers, and the rest go to more sets`() = runTest {
        val books = Array(24) { book("$it", openedAt = 100L - it) }
        val layout = BookshelfLayout(2, 4)

        suspend fun view(size: CoverSizeChoice) =
            shelf(*books, settings = BookshelfSettings(layout = layout, coverSize = size)) as BookshelfView.Books

        assertEquals(8, view(CoverSizeChoice.AUTO).books.size)
        assertEquals(3, view(CoverSizeChoice.AUTO).totalSets)
        assertEquals(BookshelfLayout(1, 3), BookshelfSettings(layout = layout, coverSize = CoverSizeChoice.LARGE).shownLayout)
        assertEquals(3, view(CoverSizeChoice.LARGE).books.size)
        assertEquals(8, view(CoverSizeChoice.LARGE).totalSets)
        assertEquals(BookshelfLayout(1, 2), BookshelfSettings(layout = layout, coverSize = CoverSizeChoice.EXTRA_LARGE).shownLayout)
        assertEquals(12, view(CoverSizeChoice.EXTRA_LARGE).totalSets)
    }

    @Test
    fun `a cover size never takes a layout below one row and one column`() {
        for (size in CoverSizeChoice.entries) {
            assertEquals(BookshelfLayout(1, 1), BookshelfLayout(1, 1).fitting(size))
        }
        assertEquals(BookshelfLayout(4, 4), BookshelfLayout(8, 8).fitting(CoverSizeChoice.EXTRA_LARGE))
    }

    @Test
    fun `a layout with fewer books than slots takes them all`() = runTest {
        val view = shelf(book("A", 2), book("B", 1), settings = BookshelfSettings(layout = BookshelfLayout(4, 8)))

        assertEquals(listOf("A", "B"), view.titles())
    }

    @Test
    fun `rows and columns are held to 1-8 and 1-8, and a new shelf is 1x4`() {
        assertEquals(BookshelfLayout(1, 1), BookshelfLayout(0, -3).coerced())
        assertEquals(BookshelfLayout(8, 8), BookshelfLayout(12, 20).coerced())
        assertEquals(BookshelfLayout(3, 5), BookshelfLayout(3, 5).coerced())
        assertEquals(BookshelfLayout(1, 4), BookshelfSettings().layout)
        assertEquals(64, BookshelfLayout(8, 8).slots)
    }

    @Test
    fun `follows the Library as it changes`() = runTest {
        val repository = FakeLibraryRepository()
        val bookshelf = GetBookshelfUseCase(repository)(BookshelfSettings())
        assertEquals(message(Notice.EmptyLibrary), bookshelf.first())

        repository.state.value = listOf(book("New", 10))

        assertEquals(listOf("New"), bookshelf.first().titles())
    }

    @Test
    fun `latest added orders by when the file changed, never-opened books included`() = runTest {
        val view = shelf(
            book("Old", openedAt = 99, modifiedAt = 10),
            book("Newest", openedAt = null, modifiedAt = 30),
            book("Newer", openedAt = null, modifiedAt = 20),
            settings = BookshelfSettings(order = BookshelfOrder.LATEST_ADDED),
        )

        assertEquals(listOf("Newest", "Newer", "Old"), view.titles())
    }

    @Test
    fun `latest added orders files of the same time by title, and those of unknown time last`() = runTest {
        val view = shelf(
            book("alder", null),
            book("cedar", null, modifiedAt = 10),
            book("Birch", null, modifiedAt = 10),
            settings = BookshelfSettings(order = BookshelfOrder.LATEST_ADDED),
        )

        assertEquals(listOf("Birch", "cedar", "alder"), view.titles())
    }

    private fun filtered(filter: BookshelfFilter) =
        BookshelfSettings(order = BookshelfOrder.LATEST_ADDED, filter = filter)

    @Test
    fun `an author filter keeps that author's books, co-authored ones for each author`() = runTest {
        val books = arrayOf(
            book("Alone", null, modifiedAt = 30).copy(authors = listOf("Terry Pratchett")),
            book("Both", null, modifiedAt = 20).copy(authors = listOf("Neil Gaiman", "Terry Pratchett")),
            book("Other", null, modifiedAt = 10).copy(authors = listOf("Neil Gaiman")),
            book("Nobody", null, modifiedAt = 40),
        )

        val pratchett = shelf(*books, settings = filtered(BookshelfFilter.Author("Terry Pratchett")))
        val gaiman = shelf(*books, settings = filtered(BookshelfFilter.Author("Neil Gaiman")))

        assertEquals(listOf("Alone", "Both"), pratchett.titles())
        assertEquals(listOf("Both", "Other"), gaiman.titles())
    }

    @Test
    fun `names differing only in case, punctuation or spacing are the same one`() = runTest {
        val view = shelf(
            book("A", null, modifiedAt = 20).copy(authors = listOf("J.R.R. Tolkien")),
            book("B", null, modifiedAt = 10).copy(authors = listOf("j r r  tolkien")),
            settings = filtered(BookshelfFilter.Author("JRR Tolkien")),
        )

        assertEquals(listOf("A", "B"), view.titles())
    }

    @Test
    fun `a series filter keeps that series' books, leaving out books without a series`() = runTest {
        val view = shelf(
            book("In", openedAt = 10).copy(series = "Dune"),
            book("Elsewhere", openedAt = 30).copy(series = "Culture"),
            book("None", openedAt = 20),
            settings = BookshelfSettings(filter = BookshelfFilter.Series("dune")),
        )

        assertEquals(listOf("In"), view.titles())
    }

    @Test
    fun `a collection filter keeps the books in that KOReader collection`() = runTest {
        val view = shelf(
            book("In", openedAt = 10).copy(collections = listOf("Favorites", "Later")),
            book("Elsewhere", openedAt = 30).copy(collections = listOf("Later")),
            book("None", openedAt = 20),
            settings = BookshelfSettings(filter = BookshelfFilter.Collection("favorites")),
        )

        assertEquals(listOf("In"), view.titles())
    }

    @Test
    fun `an empty collection says there are no books in it`() = runTest {
        val view = shelf(
            book("A", openedAt = 10),
            settings = BookshelfSettings(filter = BookshelfFilter.Collection("Favorites")),
        )

        assertEquals(Notice.NoBooksInCollection("Favorites"), (view as BookshelfView.Empty).message.notice)
    }

    @Test
    fun `a status filter keeps only books in that reading status`() = runTest {
        val view = shelf(
            book("New", openedAt = 1),
            book("Mid", openedAt = 2).copy(progress = 0.4f),
            book("Done", openedAt = 3, finished = true),
            settings = BookshelfSettings(status = StatusFilter.IN_PROGRESS),
        )

        assertEquals(listOf("Mid"), view.titles())
    }

    @Test
    fun `a minimum rating leaves out lower and unrated books`() = runTest {
        val view = shelf(
            book("Five", openedAt = 1).copy(rating = 5),
            book("Three", openedAt = 2).copy(rating = 3),
            book("Unrated", openedAt = 3),
            settings = BookshelfSettings(minRating = 4),
        )

        assertEquals(listOf("Five"), view.titles())
    }

    @Test
    fun `rating order puts the best rated first and unrated last`() = runTest {
        val view = shelf(
            book("B unrated"),
            book("A three").copy(rating = 3),
            book("C five").copy(rating = 5),
            settings = BookshelfSettings(order = BookshelfOrder.RATING),
        )

        assertEquals(listOf("C five", "A three", "B unrated"), view.titles())
    }

    @Test
    fun `no match for status and rating says so, not that the author has no books`() = runTest {
        val view = shelf(
            book("A", openedAt = 1).copy(authors = listOf("Ann")),
            settings = BookshelfSettings(filter = BookshelfFilter.Author("Ann"), minRating = 5),
        )

        assertEquals(Notice.NoBooksMatch, (view as BookshelfView.Empty).message.notice)
    }

    private fun volume(
        name: String,
        number: Double?,
        openedAt: Long? = null,
        progress: Float = 0f,
        finished: Boolean = false,
    ) = book(name, openedAt, finished = finished)
        .copy(series = "Dune", seriesNumber = number, progress = progress)

    private fun done(name: String, number: Double) = volume(name, number, progress = 1f, finished = true)

    private val seriesOrder = BookshelfSettings(
        order = BookshelfOrder.SERIES_NUMBER,
        filter = BookshelfFilter.Series("Dune"),
    )

    @Test
    fun `series number order puts unnumbered books last by title, and equal numbers by title`() = runTest {
        val view = shelf(
            volume("appendix", null),
            volume("Two", 2.0),
            volume("Atlas", null),
            volume("b side", 1.5),
            volume("A side", 1.5),
            volume("Ten", 10.0),
            settings = seriesOrder.copy(layout = BookshelfLayout(2, 4)),
        )

        assertEquals(listOf("A side", "b side", "Two", "Ten", "appendix", "Atlas"), view.titles())
    }

    @Test
    fun `a series shelf starts at the book being read, ahead of an earlier unread one`() = runTest {
        val books = arrayOf(
            done("1", 1.0),
            volume("2", 2.0),
            volume("3", 3.0, openedAt = 10, progress = 0.5f),
            volume("4", 4.0),
            volume("5", 5.0),
            volume("6", 6.0),
            volume("7", 7.0),
        )

        assertEquals(listOf("3", "4", "5", "6"), shelf(*books, settings = seriesOrder).titles())
    }

    @Test
    fun `of several books being read, the series shelf starts at the one opened most recently`() = runTest {
        val books = arrayOf(
            volume("1", 1.0, openedAt = 10, progress = 0.5f),
            volume("2", 2.0, openedAt = 30, progress = 0.1f),
            volume("3", 3.0, openedAt = 20, progress = 0.9f),
            volume("4", 4.0),
            volume("5", 5.0),
        )

        assertEquals(listOf("2", "3", "4", "5"), shelf(*books, settings = seriesOrder).titles())
    }

    @Test
    fun `with no book being read, a series shelf starts at the first unfinished one`() = runTest {
        val books = arrayOf(done("1", 1.0), done("2", 2.0), volume("3", 3.0), volume("4", 4.0), volume("5", 5.0), volume("6", 6.0))

        assertEquals(listOf("3", "4", "5", "6"), shelf(*books, settings = seriesOrder).titles())
    }

    @Test
    fun `spare slots at the end of a series are filled with the books just before`() = runTest {
        val books = arrayOf(done("1", 1.0), done("2", 2.0), done("3", 3.0), done("4", 4.0), volume("5", 5.0), volume("6", 6.0))

        assertEquals(listOf("3", "4", "5", "6"), shelf(*books, settings = seriesOrder).titles())
    }

    @Test
    fun `a finished series shows its last books`() = runTest {
        val books = Array(6) { done("${it + 1}", it + 1.0) }

        assertEquals(listOf("3", "4", "5", "6"), shelf(*books, settings = seriesOrder).titles())
    }

    @Test
    fun `hiding finished books leaves only unfinished earlier books to fill spare slots`() = runTest {
        val books = arrayOf(
            done("1", 1.0),
            volume("2", 2.0),
            done("3", 3.0),
            volume("4", 4.0, openedAt = 10, progress = 0.5f),
            volume("5", 5.0),
        )

        val view = shelf(*books, settings = seriesOrder.copy(hideFinished = true))

        assertEquals(listOf("2", "4", "5"), view.titles())
    }

    @Test
    fun `series number order is offered only with a series filter`() {
        val offered = listOf(null, BookshelfFilter.Author("Frank Herbert"), BookshelfFilter.Series("Dune"))
            .map { BookshelfOrder.SERIES_NUMBER in BookshelfSettings(filter = it).orders }

        assertEquals(listOf(false, false, true), offered)
    }

    @Test
    fun `choosing a series preselects series number order, which can still be changed`() = runTest {
        val chosen = BookshelfSettings().withFilter(BookshelfFilter.Series("Dune"))

        assertEquals(BookshelfOrder.SERIES_NUMBER, chosen.order)
        val reordered = chosen.copy(order = BookshelfOrder.LATEST_OPENED)
        val view = shelf(volume("1", 1.0, openedAt = 10), volume("2", 2.0, openedAt = 20), settings = reordered)
        assertEquals(listOf("2", "1"), view.titles())
    }

    @Test
    fun `leaving a series filter drops series number order, keeping any other order`() {
        val series = BookshelfSettings().withFilter(BookshelfFilter.Series("Dune"))
        val added = BookshelfSettings(order = BookshelfOrder.LATEST_ADDED)

        assertEquals(BookshelfOrder.LATEST_OPENED, series.withFilter(null).order)
        assertEquals(BookshelfOrder.LATEST_OPENED, series.withFilter(BookshelfFilter.Author("A")).order)
        assertEquals(BookshelfOrder.LATEST_ADDED, added.withFilter(BookshelfFilter.Author("A")).order)
    }

    private suspend fun headingOf(settings: BookshelfSettings) =
        (shelf(volume("1", 1.0, openedAt = 10), settings = settings) as BookshelfView.Books).heading

    @Test
    fun `a filtered shelf can carry its author or series name as a heading, off by default`() = runTest {
        val series = BookshelfSettings(filter = BookshelfFilter.Series("Dune"))

        assertEquals(null, headingOf(series))
        assertEquals(ShelfHeading.Words("Dune"), headingOf(series.copy(showHeading = true)))
    }

    @Test
    fun `a shelf without a filter can carry its order as a heading`() = runTest {
        assertEquals(null, headingOf(BookshelfSettings()))
        assertEquals(ShelfHeading.ForOrder(BookshelfOrder.LATEST_OPENED), headingOf(BookshelfSettings(showHeading = true)))
        assertEquals(
            ShelfHeading.ForOrder(BookshelfOrder.LATEST_ADDED),
            headingOf(BookshelfSettings(showHeading = true, order = BookshelfOrder.LATEST_ADDED)),
        )
    }

    @Test
    fun `a typed heading replaces the default, and a blank one keeps it`() = runTest {
        val shown = BookshelfSettings(showHeading = true)

        assertEquals(ShelfHeading.Words("To read next"), headingOf(shown.copy(headingText = "  To read next ")))
        assertEquals(ShelfHeading.ForOrder(BookshelfOrder.LATEST_OPENED), headingOf(shown.copy(headingText = "   ")))
        // Off means off, whatever was typed.
        assertEquals(null, headingOf(BookshelfSettings(headingText = "To read next")))
    }

    @Test
    fun `an order the filter does not allow is named by the order actually used`() = runTest {
        val author = BookshelfSettings(showHeading = true, order = BookshelfOrder.SERIES_NUMBER)

        assertEquals(ShelfHeading.ForOrder(BookshelfOrder.LATEST_OPENED), headingOf(author))
    }

    private fun message(notice: Notice, tap: WidgetTap = WidgetTap.OpenSettings) =
        BookshelfView.Empty(LibraryMessage(notice, tap))

    private suspend fun shelfWith(
        status: LibraryStatus,
        vararg books: LibraryBook,
        settings: BookshelfSettings = BookshelfSettings(),
    ): BookshelfView {
        val repository = FakeLibraryRepository(*books)
        repository.statusState.value = status
        return GetBookshelfUseCase(repository)(settings).first()
    }

    @Test
    fun `without Books access it says so, and a tap opens that access step, even with books indexed`() = runTest {
        val view = shelfWith(READY.copy(booksAccess = false), book("A", 10))

        assertEquals(
            message(Notice.AllowBooksAccess, WidgetTap.OpenAccess(StorageTarget.BOOKS)),
            view,
        )
    }

    @Test
    fun `without KOReader access it says so, and a tap opens that access step`() = runTest {
        val view = shelfWith(READY.copy(koreaderAccess = false), book("A", 10))

        assertEquals(
            message(Notice.AllowKoreaderAccess, WidgetTap.OpenAccess(StorageTarget.KOREADER)),
            view,
        )
    }

    @Test
    fun `before the first book is found it says the Library is being scanned`() = runTest {
        assertEquals(message(Notice.ScanningLibrary), shelfWith(READY.copy(scanned = false)))
    }

    @Test
    fun `books found during the first scan show at once`() = runTest {
        assertEquals(listOf("A"), shelfWith(READY.copy(scanned = false), book("A", 10)).titles())
    }

    @Test
    fun `while the first scan has found nothing to show yet, it doesn't claim there is none`() = runTest {
        val view = shelfWith(
            READY.copy(scanned = false),
            book("A", 10).copy(authors = listOf("Someone Else")),
            settings = filtered(BookshelfFilter.Author("Ann Leckie")),
        )

        assertEquals(message(Notice.ScanningLibrary), view)
    }

    @Test
    fun `an author or series with no books is named`() = runTest {
        val books = arrayOf(book("A", 10))

        assertEquals(
            message(Notice.NoBooksByAuthor("Ann Leckie")),
            shelf(*books, settings = filtered(BookshelfFilter.Author("Ann Leckie"))),
        )
        assertEquals(
            message(Notice.NoBooksInSeries("Imperial Radch")),
            shelf(*books, settings = seriesOrder.copy(filter = BookshelfFilter.Series("Imperial Radch"))),
        )
    }

    @Test
    fun `a filtered shelf puts never-opened books after the opened ones, latest added first`() = runTest {
        fun by(book: LibraryBook) = book.copy(authors = listOf("Ann Leckie"))

        val view = shelf(
            by(book("Old arrival", null, modifiedAt = 10)),
            by(book("Opened", openedAt = 5, modifiedAt = 1)),
            by(book("New arrival", null, modifiedAt = 20)),
            book("Someone else", openedAt = 50),
            settings = BookshelfSettings(filter = BookshelfFilter.Author("Ann Leckie")),
        )

        assertEquals(listOf("Opened", "New arrival", "Old arrival"), view.titles())
    }

    @Test
    fun `when hiding finished books leaves nothing, it says so, in every order`() = runTest {
        val hidden = listOf(
            BookshelfSettings(hideFinished = true),
            BookshelfSettings(order = BookshelfOrder.LATEST_ADDED, hideFinished = true),
            seriesOrder.copy(hideFinished = true),
        )

        hidden.forEach { settings ->
            val view = shelf(done("1", 1.0).copy(lastOpened = Instant.ofEpochSecond(1)), settings = settings)
            assertEquals(message(Notice.NoUnfinishedBooks), view)
        }
    }

    @Test
    fun `follows access and scanning as they change`() = runTest {
        val repository = FakeLibraryRepository()
        val bookshelf = GetBookshelfUseCase(repository)(BookshelfSettings())
        repository.statusState.value = READY.copy(scanned = false)
        assertEquals(message(Notice.ScanningLibrary), bookshelf.first())

        repository.statusState.value = READY

        assertEquals(message(Notice.EmptyLibrary), bookshelf.first())
    }

    private val all4x8 = BookshelfLayout(rows = 4, columns = 8)

    @Test
    fun `title order sorts every book A to Z ignoring case, opened or not`() = runTest {
        val view = shelf(
            book("cedar", 10), book("Birch", null), book("alder", 5), book("Dune", null, title = null),
            settings = BookshelfSettings(order = BookshelfOrder.TITLE, layout = all4x8),
        )

        assertEquals(listOf("alder", "Birch", "cedar", "Dune"), view.titles())
    }

    @Test
    fun `title order respects an author filter and hide finished books`() = runTest {
        val view = shelf(
            book("D", 1).copy(authors = listOf("Ann")),
            book("B", 1).copy(authors = listOf("Ann")),
            book("C", 1, finished = true).copy(authors = listOf("Ann")),
            book("A", 1).copy(authors = listOf("Bob")),
            settings = BookshelfSettings(
                order = BookshelfOrder.TITLE, layout = all4x8, hideFinished = true,
                filter = BookshelfFilter.Author("ann"),
            ),
        )

        assertEquals(listOf("B", "D"), view.titles())
    }

    @Test
    fun `author order sorts by first author as written ignoring case, then series and number, then title`() = runTest {
        val view = shelf(
            book("T5", 1).copy(authors = listOf("bob"), series = "Z", seriesNumber = 1.0),
            book("T4", 1).copy(authors = listOf("Ann", "Zed"), series = "B", seriesNumber = 2.0),
            book("T3", 1).copy(authors = listOf("ann"), series = "B", seriesNumber = 1.5),
            book("T2", 1).copy(authors = listOf("ANN"), series = "a", seriesNumber = 9.0),
            book("T1b", 1).copy(authors = listOf("Ann"), series = "A"),
            book("T1a", 1).copy(authors = listOf("Ann"), series = "A"),
            settings = BookshelfSettings(order = BookshelfOrder.AUTHOR, layout = all4x8),
        )

        assertEquals(listOf("T2", "T1a", "T1b", "T3", "T4", "T5"), view.titles())
    }

    @Test
    fun `author order puts books without an author last, by title`() = runTest {
        val view = shelf(
            book("B", 1), book("Z", 1).copy(authors = listOf("Zoe")), book("A", 1).copy(authors = listOf(" ")),
            book("Y", 1).copy(authors = listOf("Yan")),
            settings = BookshelfSettings(order = BookshelfOrder.AUTHOR, layout = all4x8),
        )

        assertEquals(listOf("Y", "Z", "A", "B"), view.titles())
    }

    @Test
    fun `author order respects a series filter and hide finished books`() = runTest {
        val view = shelf(
            book("S2", 1).copy(authors = listOf("Bea"), series = "Saga", seriesNumber = 2.0),
            book("S1", 1).copy(authors = listOf("Abe"), series = "Saga", seriesNumber = 1.0),
            book("S3", 1, finished = true).copy(authors = listOf("Abe"), series = "Saga", seriesNumber = 3.0),
            book("Other", 1).copy(authors = listOf("Abe"), series = "Else"),
            settings = BookshelfSettings(
                order = BookshelfOrder.AUTHOR, layout = all4x8, hideFinished = true,
                filter = BookshelfFilter.Series("Saga"),
            ),
        )

        assertEquals(listOf("S1", "S2"), view.titles())
    }

    @Test
    fun `title and author are offered with or without a filter, series number only with a series`() {
        val plain = BookshelfSettings().orders
        val series = BookshelfSettings(filter = BookshelfFilter.Series("Saga")).orders

        assertTrue(BookshelfOrder.TITLE in plain && BookshelfOrder.AUTHOR in plain)
        assertTrue(BookshelfOrder.SERIES_NUMBER !in plain)
        assertTrue(BookshelfOrder.TITLE in series && BookshelfOrder.AUTHOR in series)
        assertTrue(BookshelfOrder.SERIES_NUMBER in series)
    }

    @Test
    fun `changing the filter keeps a title or author order`() {
        val author = BookshelfSettings(order = BookshelfOrder.AUTHOR).withFilter(BookshelfFilter.Author("Ann"))
        val title = BookshelfSettings(order = BookshelfOrder.TITLE).withFilter(null)

        assertEquals(BookshelfOrder.AUTHOR, author.order)
        assertEquals(BookshelfOrder.TITLE, title.order)
    }

    // Bookshelf sets: 2 by 2 slots, nine books A..I by title.

    private val nine = ('A'..'I').map { book(it.toString(), null) }.toTypedArray()
    private val twoByTwo = BookshelfSettings(layout = BookshelfLayout(2, 2), order = BookshelfOrder.TITLE)

    private suspend fun set(n: Int?, settings: BookshelfSettings = twoByTwo, vararg books: LibraryBook = nine) =
        GetBookshelfUseCase(FakeLibraryRepository(*books))(settings, set = n).first() as BookshelfView.Books

    @Test
    fun `the first set is set 0 of as many sets as the books fill`() = runTest {
        val view = set(0)

        assertEquals(listOf("A", "B", "C", "D"), view.books.map { it.title })
        assertEquals(0, view.set)
        assertEquals(3, view.totalSets)
        assertTrue(view.hasSets)
    }

    @Test
    fun `a middle set follows the one before`() = runTest {
        val view = set(1)

        assertEquals(listOf("E", "F", "G", "H"), view.books.map { it.title })
        assertEquals(0, view.previousSet)
        assertEquals(2, view.nextSet)
    }

    @Test
    fun `the last set holds what is left and its next set wraps to the first`() = runTest {
        val view = set(2)

        assertEquals(listOf("I"), view.books.map { it.title })
        assertEquals(0, view.nextSet)
        assertEquals(1, view.previousSet)
    }

    @Test
    fun `the first set's previous set wraps to the last`() = runTest {
        assertEquals(2, set(0).previousSet)
    }

    @Test
    fun `no set asked for shows the first set`() = runTest {
        assertEquals(0, set(null).set)
    }

    @Test
    fun `a set past the end shows the last set`() = runTest {
        val view = set(7)

        assertEquals(listOf("I"), view.books.map { it.title })
        assertEquals(2, view.set)
    }

    @Test
    fun `a negative set shows the first set`() = runTest {
        assertEquals(0, set(-3).set)
    }

    @Test
    fun `books that fill the sets exactly leave no empty last set`() = runTest {
        val view = set(1, books = nine.take(8).toTypedArray())

        assertEquals(listOf("E", "F", "G", "H"), view.books.map { it.title })
        assertEquals(2, view.totalSets)
    }

    @Test
    fun `a shelf that fits all its books has one set and no way to go anywhere`() = runTest {
        val view = set(0, books = nine.take(4).toTypedArray())

        assertEquals(1, view.totalSets)
        assertTrue(!view.hasSets)
    }

    @Test
    fun `sets that shrink with the Library are clamped on the next emission`() = runTest {
        val repo = FakeLibraryRepository(*nine)
        val views = GetBookshelfUseCase(repo)(twoByTwo, set = 2).first() as BookshelfView.Books
        assertEquals(listOf("I"), views.books.map { it.title })
        repo.state.value = nine.take(5)

        val view = GetBookshelfUseCase(repo)(twoByTwo, set = 2).first() as BookshelfView.Books

        assertEquals(1, view.set)
        assertEquals(listOf("E"), view.books.map { it.title })
    }

    @Test
    fun `sets never repeat or skip a book in the latest opened order`() = runTest {
        val opened = (1..9).map { book("B$it", it.toLong()) }.toTypedArray()
        val settings = BookshelfSettings(layout = BookshelfLayout(1, 4))

        val all = (0..2).flatMap { n -> set(n, settings, *opened).books.map { it.title } }

        assertEquals((9 downTo 1).map { "B$it" }, all)
    }

    @Test
    fun `a series shelf first shows the books from the current one on`() = runTest {
        val volumes = (1..7).map { volume("V$it", it.toDouble(), progress = if (it < 5) 1f else 0f, finished = it < 5) }
            .toTypedArray()
        val settings = seriesOrder.copy(layout = BookshelfLayout(1, 2))

        val first = set(null, settings, *volumes)

        assertEquals(listOf("V5", "V6"), first.books.map { it.title })
        assertEquals(2, first.set)
        assertEquals(4, first.totalSets)
        assertEquals(listOf("V1", "V2"), set(0, settings, *volumes).books.map { it.title })
    }

    @Test
    fun `series number sets run from the first book and reach the earlier ones by wrapping`() = runTest {
        val volumes = (1..7).map { volume("V$it", it.toDouble(), progress = if (it < 5) 1f else 0f, finished = it < 5) }
            .toTypedArray()
        val settings = seriesOrder.copy(layout = BookshelfLayout(1, 2))

        assertEquals(listOf("V1", "V2"), set(0, settings, *volumes).books.map { it.title })
        assertEquals(listOf("V3", "V4"), set(1, settings, *volumes).books.map { it.title })
        assertEquals(3, set(0, settings, *volumes).previousSet)
    }

    @Test
    fun `series number sets keep every set full, moving the last in`() = runTest {
        val volumes = (1..5).map { volume("V$it", it.toDouble()) }.toTypedArray()
        val settings = seriesOrder.copy(layout = BookshelfLayout(1, 3))

        val last = set(1, settings, *volumes)

        assertEquals(listOf("V3", "V4", "V5"), last.books.map { it.title })
        assertEquals(2, last.totalSets)
    }
}
