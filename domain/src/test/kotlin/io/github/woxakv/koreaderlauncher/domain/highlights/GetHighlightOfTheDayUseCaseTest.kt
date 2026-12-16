package io.github.woxakv.koreaderlauncher.domain.highlights

import io.github.woxakv.koreaderlauncher.domain.library.Notice
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.domain.library.BookHighlight
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class GetHighlightOfTheDayUseCaseTest {

    private class Clock(private var instant: Instant) : TimeProvider {
        override fun now(): Instant = instant
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    private fun library(books: List<LibraryBook>, koreader: Boolean = true) = object : LibraryRepository {
        override val books: Flow<List<LibraryBook>> = flowOf(books)
        override val status: Flow<LibraryStatus> =
            flowOf(LibraryStatus(booksAccess = true, koreaderAccess = koreader, scanned = true))
        override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
        override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
    }

    private fun book(name: String, vararg texts: String) = LibraryBook(
        path = "/Books/$name.epub",
        contentUri = "content://books/$name",
        title = name,
        highlights = texts.map { BookHighlight(it, note = "note on $it") },
    )

    private val day = Instant.parse("2026-12-10T10:00:00Z")

    @Test
    fun `shows the same highlight all day, whatever order the books come in`() = runTest {
        val a = book("A", "one", "two")
        val b = book("B", "three")
        val first = GetHighlightOfTheDayUseCase(library(listOf(a, b)), Clock(day))()
        val second = GetHighlightOfTheDayUseCase(library(listOf(b, a)), Clock(day.plusSeconds(3600)))()

        assertEquals(first, second)
        assertTrue(first is HighlightOfTheDay.Highlight)
    }

    @Test
    fun `a highlight carries its book title and a tap that opens the book`() = runTest {
        val shown = GetHighlightOfTheDayUseCase(library(listOf(book("Dune", "fear"))), Clock(day))()

        shown as HighlightOfTheDay.Highlight
        assertEquals("fear", shown.text)
        assertEquals("note on fear", shown.note)
        assertEquals("Dune", shown.bookTitle)
    }

    @Test
    fun `without highlights it says so`() = runTest {
        val shown = GetHighlightOfTheDayUseCase(library(listOf(book("Dune"))), Clock(day))()

        assertEquals(Notice.NoHighlights, (shown as HighlightOfTheDay.Empty).message.notice)
    }

    @Test
    fun `without KOReader access it asks for the folder`() = runTest {
        val shown = GetHighlightOfTheDayUseCase(library(emptyList(), koreader = false), Clock(day))()

        assertEquals(Notice.AllowKoreaderAccess, (shown as HighlightOfTheDay.Empty).message.notice)
    }
}
