package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.core.result.Try
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class GetNextInSeriesUseCaseTest {

    private class FakeLibraryRepository(
        books: List<LibraryBook>,
        status: LibraryStatus = SCANNED,
    ) : LibraryRepository {
        override val books: Flow<List<LibraryBook>> = MutableStateFlow(books)
        override val status: Flow<LibraryStatus> = MutableStateFlow(status)
        override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
        override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
    }

    private fun book(
        title: String,
        series: String? = "Saga",
        number: Double? = null,
        openedAt: Long? = null,
        progress: Float = 0f,
        finished: Boolean = false,
    ) = LibraryBook(
        path = "/storage/emulated/0/Books/$title.epub",
        contentUri = "content://books/$title",
        title = title,
        series = series,
        seriesNumber = number,
        lastOpened = openedAt?.let(Instant::ofEpochSecond),
        progress = progress,
        finished = finished,
    )

    private suspend fun view(vararg books: LibraryBook): NextInSeriesView =
        GetNextInSeriesUseCase(FakeLibraryRepository(books.toList()))(NextInSeriesSettings()).first()

    private suspend fun shown(vararg books: LibraryBook): NextInSeriesView.Next =
        view(*books) as NextInSeriesView.Next

    private suspend fun shownTitle(vararg books: LibraryBook): String = shown(*books).book.title

    @Test
    fun `follows the series of the most recently opened book that has one`() = runTest {
        val title = shownTitle(
            book("Old", series = "Other", number = 1.0, openedAt = 10, progress = 0.5f),
            book("Recent", number = 1.0, openedAt = 20, progress = 0.5f),
            book("Standalone", series = null, openedAt = 30, progress = 0.5f),
        )

        assertEquals("Recent", title)
    }

    @Test
    fun `shows the book being read, on hold included, before an earlier unread one`() = runTest {
        val title = shownTitle(
            book("One", number = 1.0),
            book("Two", number = 2.0, openedAt = 10, progress = 0.3f),
            book("Three", number = 3.0, openedAt = 20, progress = 0.1f),
        )

        assertEquals("Three", title)
    }

    @Test
    fun `with none being read, shows the lowest numbered unfinished book, unnumbered ones last`() = runTest {
        val finished = book("One", number = 1.0, openedAt = 10, finished = true)

        assertEquals("Half", shownTitle(finished, book("Aside"), book("Two", number = 2.0), book("Half", number = 1.5)))
        assertEquals("Aside", shownTitle(finished, book("Zebra"), book("Aside")))
    }

    @Test
    fun `names differing only in case, punctuation or spacing are one series`() = runTest {
        val title = shownTitle(
            book("One", series = "The Saga", number = 1.0),
            book("Two", series = "the-saga", number = 2.0, openedAt = 10, finished = true),
        )

        assertEquals("One", title)
    }

    @Test
    fun `a finished series moves on to the next most recently read one with something unfinished`() = runTest {
        val title = shownTitle(
            book("Done", series = "Latest", number = 1.0, openedAt = 40, finished = true),
            book("Also done", series = "Second", number = 1.0, openedAt = 30, finished = true),
            book("Waiting", series = "Third", number = 2.0),
            book("Read in third", series = "Third", number = 1.0, openedAt = 20, finished = true),
            book("Older", series = "Fourth", openedAt = 10, progress = 0.5f),
        )

        assertEquals("Waiting", title)
    }

    @Test
    fun `carries the cover and its marks, series name, author, and a tap that opens the book`() = runTest {
        val next = shown(
            book("Two", series = "The Saga", number = 2.0, openedAt = 10, progress = 0.4f).copy(
                authors = listOf("Ann Leckie", "Max Gladstone"),
                coverPath = "/covers/two.jpg",
                pageCount = 300,
            ),
            book("One", series = "The Saga", number = 1.0, finished = true),
        )

        assertEquals(
            NextInSeriesView.Next(
                book = ShelfBook(
                    title = "Two",
                    coverPath = "/covers/two.jpg",
                    tap = WidgetTap.OpenBook("/storage/emulated/0/Books/Two.epub", "content://books/Two"),
                    marks = CoverMarks(finished = false, progress = 0.4f, pageCount = 300, seriesNumber = 2.0),
                ),
                series = "The Saga",
                author = "Ann Leckie, Max Gladstone",
                missingNumber = null,
            ),
            next,
        )
    }

    @Test
    fun `a book with no known author names none`() = runTest {
        assertEquals(null, shown(book("A", openedAt = 10)).author)
    }

    private suspend fun missingBefore(number: Double?, vararg others: Double): Int? {
        val earlier = others.mapIndexed { index, it -> book("Read $index", number = it, finished = true) }
        val shown = book("Shown", number = number, openedAt = 10, progress = 0.5f)
        return shown(shown, *earlier.toTypedArray()).missingNumber
    }

    @Test
    fun `reports the whole number just before the shown book when the Library lacks it`() = runTest {
        assertEquals(3, missingBefore(4.0, 1.0, 2.0))
        assertEquals(null, missingBefore(4.0, 3.0))
        // Only the number just before: an earlier gap says nothing.
        assertEquals(null, missingBefore(4.0, 1.0, 3.0))
    }

    @Test
    fun `fractional numbers sort in place, and only a whole number can be missing`() = runTest {
        assertEquals(3, missingBefore(4.0, 3.5))
        assertEquals(null, missingBefore(2.5, 2.0))
        assertEquals(2, missingBefore(2.5, 1.0))
        assertEquals(null, missingBefore(2.0, 1.0, 1.5))
    }

    @Test
    fun `nothing is missing before the first book or an unnumbered one`() = runTest {
        assertEquals(null, missingBefore(1.0))
        assertEquals(null, missingBefore(0.5))
        assertEquals(null, missingBefore(null))
    }

    @Test
    fun `a number held by another spelling of the series is not missing`() = runTest {
        val next = shown(
            book("Two", series = "The Saga", number = 2.0, openedAt = 10, progress = 0.5f),
            book("One", series = "the saga", number = 1.0),
        )

        assertEquals(null, next.missingNumber)
    }

    private suspend fun pinned(series: String, vararg books: LibraryBook): NextInSeriesView =
        GetNextInSeriesUseCase(FakeLibraryRepository(books.toList()))(NextInSeriesSettings(series)).first()

    @Test
    fun `a pinned widget keeps to its series, in any spelling, opened or not`() = runTest {
        val view = pinned(
            "the-saga",
            book("Elsewhere", series = "Other", number = 1.0, openedAt = 20, progress = 0.5f),
            book("Two", series = "The Saga", number = 2.0),
            book("One", series = "The Saga", number = 1.0),
        )

        assertEquals("One", (view as NextInSeriesView.Next).book.title)
    }

    @Test
    fun `a pinned, finished series says so with its last cover, which opens that book`() = runTest {
        val view = pinned(
            "the saga",
            book("Two", series = "The Saga", number = 2.0, finished = true).copy(coverPath = "/covers/two.jpg"),
            book("One", series = "The Saga", number = 1.0, openedAt = 20, finished = true),
            book("Waiting", series = "Other", number = 1.0, openedAt = 30),
        )

        assertEquals(
            NextInSeriesView.SeriesFinished(
                book = ShelfBook(
                    title = "Two",
                    coverPath = "/covers/two.jpg",
                    tap = WidgetTap.OpenBook("/storage/emulated/0/Books/Two.epub", "content://books/Two"),
                    marks = CoverMarks(finished = true, seriesNumber = 2.0),
                ),
                series = "The Saga",
            ),
            view,
        )
    }

    private suspend fun message(
        vararg books: LibraryBook,
        pinnedTo: String? = null,
        status: LibraryStatus = SCANNED,
    ): LibraryMessage {
        val useCase = GetNextInSeriesUseCase(FakeLibraryRepository(books.toList(), status))
        return (useCase(NextInSeriesSettings(pinnedTo)).first() as NextInSeriesView.Empty).message
    }

    @Test
    fun `missing access is named and leads to its step, even with books indexed earlier`() = runTest {
        val indexed = book("A", openedAt = 10)

        assertEquals(LibraryMessage.NO_BOOKS_ACCESS, message(indexed, status = SCANNED.copy(booksAccess = false)))
        assertEquals(
            LibraryMessage.NO_KOREADER_ACCESS,
            message(indexed, pinnedTo = "Saga", status = SCANNED.copy(koreaderAccess = false)),
        )
    }

    @Test
    fun `says it is scanning until the first scan finds something it could show`() = runTest {
        val scanning = SCANNED.copy(scanned = false)
        val alone = book("Alone", series = null)
        val done = book("Done", openedAt = 10, finished = true)

        assertEquals(LibraryMessage.SCANNING, message(status = scanning))
        assertEquals(LibraryMessage.SCANNING, message(alone, status = scanning))
        assertEquals(LibraryMessage.SCANNING, message(done, status = scanning))
        assertEquals(LibraryMessage.SCANNING, message(alone, pinnedTo = "Saga", status = scanning))
        // The rest of the series may still turn up.
        assertEquals(LibraryMessage.SCANNING, message(done, pinnedTo = "Saga", status = scanning))
    }

    @Test
    fun `an empty Library says so`() = runTest {
        assertEquals(LibraryMessage.NO_BOOKS, message())
        assertEquals(LibraryMessage.NO_BOOKS, message(pinnedTo = "Saga"))
    }

    @Test
    fun `with no series among the books, automatic says none was found`() = runTest {
        assertEquals(LibraryMessage(Notice.NoSeries), message(book("Alone", series = null, openedAt = 10)))
    }

    @Test
    fun `automatic says all series are finished only when every one is`() = runTest {
        val finished = LibraryMessage(Notice.AllSeriesFinished)
        val done = book("Done", openedAt = 10, finished = true)

        assertEquals(finished, message(done))
        assertEquals(finished, message(done, book("Also done", series = "Other", finished = true)))
        // Finished books that KOReader's history no longer holds.
        assertEquals(finished, message(book("Long ago", finished = true)))
    }

    @Test
    fun `with every opened series finished and another unopened, says no unfinished one was opened`() = runTest {
        assertEquals(
            LibraryMessage(Notice.NoUnfinishedSeries),
            message(book("Done", openedAt = 10, finished = true), book("Unopened", series = "Other")),
        )
    }

    @Test
    fun `automatic says no series is opened while none has been`() = runTest {
        assertEquals(
            LibraryMessage(Notice.NoSeriesOpened),
            message(book("Unopened"), book("Alone", series = null, openedAt = 10)),
        )
    }

    @Test
    fun `a pinned series that disappeared is named, and automatic does not take over`() = runTest {
        val message = message(book("Elsewhere", series = "Other", openedAt = 10), pinnedTo = "The Saga")

        assertEquals(LibraryMessage(Notice.NoBooksInSeries("The Saga"), WidgetTap.OpenSettings), message)
    }

    private companion object {
        val SCANNED = LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true)
    }
}
