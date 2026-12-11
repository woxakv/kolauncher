package io.github.woxakv.koreaderlauncher.domain.library

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class LibraryListingTest {

    private fun book(title: String, author: String? = null, series: String? = null, opened: Long? = null) =
        LibraryBook(
            path = "/Books/$title.epub",
            contentUri = "content://$title",
            title = title,
            authors = listOfNotNull(author),
            series = series,
            lastOpened = opened?.let(Instant::ofEpochSecond),
        )

    private val books = listOf(
        book("Dune", "Frank Herbert", "Dune", opened = 10),
        book("Emma", "Jane Austen", opened = 30),
        book("Cien años de soledad", "Gabriel García Márquez", opened = 20),
    )

    @Test
    fun `search matches title, author and series, ignoring case and accents`() {
        assertEquals(listOf("Emma"), listLibrary(books, "austen", LibrarySort.TITLE).map { it.displayTitle })
        assertEquals(listOf("Dune"), listLibrary(books, "FRANK", LibrarySort.TITLE).map { it.displayTitle })
        assertEquals(
            listOf("Cien años de soledad"),
            listLibrary(books, "garcia marquez", LibrarySort.TITLE).map { it.displayTitle },
        )
    }

    @Test
    fun `orders by title, author and last opened`() {
        assertEquals(
            listOf("Cien años de soledad", "Dune", "Emma"),
            listLibrary(books, "", LibrarySort.TITLE).map { it.displayTitle },
        )
        assertEquals(
            listOf("Dune", "Cien años de soledad", "Emma"),
            listLibrary(books, "", LibrarySort.AUTHOR).map { it.displayTitle },
        )
        assertEquals(
            listOf("Emma", "Cien años de soledad", "Dune"),
            listLibrary(books, "", LibrarySort.LATEST_OPENED).map { it.displayTitle },
        )
    }

    @Test
    fun `the subtitle joins authors and the series with its number`() {
        assertEquals("Frank Herbert · Dune #2", book("Dune Messiah", "Frank Herbert", "Dune").copy(seriesNumber = 2.0).subtitle())
        assertEquals(null, book("Untitled").subtitle())
    }
}
