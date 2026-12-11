package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.core.result.Try
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetLibraryNamesUseCaseTest {

    private var count = 0

    private fun book(vararg authors: String, series: String? = null) = LibraryBook(
        path = "/storage/emulated/0/Books/${count++}.epub",
        contentUri = "content://books/$count",
        authors = authors.toList(),
        series = series,
    )

    private suspend fun names(
        vararg books: LibraryBook,
        status: LibraryStatus = LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true),
    ): LibraryNames {
        val repository = object : LibraryRepository {
            override val books: Flow<List<LibraryBook>> = flowOf(books.toList())
            override val status: Flow<LibraryStatus> = flowOf(status)
            override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
            override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
        }
        return GetLibraryNamesUseCase(repository)().first()
    }

    @Test
    fun `lists the collections that hold books, with their number of books`() = runTest {
        val names = names(
            book().copy(collections = listOf("Favorites", "Later")),
            book().copy(collections = listOf("favorites")),
            book(),
        )

        assertEquals(listOf(LibraryName("Favorites", 2), LibraryName("Later", 1)), names.collections)
    }

    @Test
    fun `without KOReader access the collections say to choose the folder`() = runTest {
        val names = names(book(), status = LibraryStatus(booksAccess = true, koreaderAccess = false, scanned = true))

        assertEquals("Choose the KOReader folder to see collections", names.noCollectionsReason)
    }

    @Test
    fun `lists every author and series with its number of books, by name`() = runTest {
        val names = names(
            book("Terry Pratchett", "Neil Gaiman"),
            book("Terry Pratchett", series = "Discworld"),
            book("iain Banks", series = "Culture"),
            book(),
        )

        assertEquals(
            listOf(LibraryName("iain Banks", 1), LibraryName("Neil Gaiman", 1), LibraryName("Terry Pratchett", 2)),
            names.authors,
        )
        assertEquals(listOf(LibraryName("Culture", 1), LibraryName("Discworld", 1)), names.series)
    }

    @Test
    fun `spellings differing in case, punctuation or spacing are one entry, written the commonest way`() = runTest {
        val names = names(
            book("J.R.R. Tolkien"),
            book("J.R.R. Tolkien"),
            book("jrr tolkien"),
            // The same author twice on one book is still one book.
            book("J.R.R. Tolkien", "J. R. R. Tolkien"),
        )

        assertEquals(listOf(LibraryName("J.R.R. Tolkien", 4)), names.authors)
    }

    @Test
    fun `says why there is no author or series to pick`() = runTest {
        val names = names(book())

        assertEquals("No authors found", names.noAuthorsReason)
        assertEquals("No series found", names.noSeriesReason)
    }

    @Test
    fun `during the first scan an empty list is still scanning, and what is found can be picked`() = runTest {
        val scanning = LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = false)

        val names = names(book("Ann Leckie"), status = scanning)

        assertEquals(listOf(LibraryName("Ann Leckie", 1)), names.authors)
        assertEquals(null, names.noAuthorsReason)
        assertEquals("Still scanning", names.noSeriesReason)
    }

    @Test
    fun `without Books access, that is the reason`() = runTest {
        val names = names(status = LibraryStatus(booksAccess = false, koreaderAccess = true, scanned = false))

        assertEquals("Allow access to your Books folder", names.noAuthorsReason)
        assertEquals("Allow access to your Books folder", names.noSeriesReason)
    }
}
