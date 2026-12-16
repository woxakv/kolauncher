package io.github.woxakv.koreaderlauncher.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryStacksTest {

    private fun book(
        name: String,
        folder: List<String> = emptyList(),
        authors: List<String> = emptyList(),
        series: String? = null,
        collections: List<String> = emptyList(),
    ) = LibraryBook(
        path = "/books/${folder.joinToString("/")}/$name.epub",
        contentUri = "content://$name",
        title = name,
        folder = folder,
        authors = authors,
        series = series,
        collections = collections,
    )

    private fun List<BookStack>.names() = map { it.name.written() }

    private fun StackName.written() = when (this) {
        is StackName.Named -> text
        is StackName.Ungrouped -> "<no $by>"
    }

    private fun List<LibraryBook>.titles() = map { it.displayTitle }

    @Test
    fun `no grouping makes no stacks`() {
        assertEquals(emptyList<BookStack>(), LibraryStacks.stacks(listOf(book("a")), GroupBy.NONE))
    }

    @Test
    fun `stacks are sorted A to Z ignoring case, with a count each`() {
        val books = listOf(
            book("1", authors = listOf("zed")),
            book("2", authors = listOf("Alpha")),
            book("3", authors = listOf("Alpha")),
        )
        val stacks = LibraryStacks.stacks(books, GroupBy.AUTHOR)
        assertEquals(listOf("Alpha", "zed"), stacks.names())
        assertEquals(listOf(2, 1), stacks.map { it.count })
    }

    @Test
    fun `a book with two authors or two collections is in each of their stacks`() {
        val shared = book("both", authors = listOf("A. One", "B. Two"), collections = listOf("Favorites", "To read"))
        assertEquals(listOf("A. One", "B. Two"), LibraryStacks.stacks(listOf(shared), GroupBy.AUTHOR).names())
        assertEquals(listOf("Favorites", "To read"), LibraryStacks.stacks(listOf(shared), GroupBy.COLLECTION).names())
    }

    @Test
    fun `spellings of one name share a stack`() {
        val books = listOf(book("1", series = "The Expanse"), book("2", series = "the expanse"))
        val stacks = LibraryStacks.stacks(books, GroupBy.SERIES)
        assertEquals(1, stacks.size)
        assertEquals(2, stacks.single().count)
    }

    @Test
    fun `books with no group share one last stack`() {
        val books = listOf(book("loose"), book("in", series = "Aaa"))
        val stacks = LibraryStacks.stacks(books, GroupBy.SERIES)
        assertEquals(listOf("Aaa", "<no SERIES>"), stacks.names())
        assertTrue(stacks.last().ungrouped)
        assertFalse(stacks.first().ungrouped)
    }

    @Test
    fun `the covers on a stack are its first books in the order given`() {
        val books = listOf(book("1", series = "S"), book("2", series = "S"), book("3", series = "S"), book("4", series = "S"))
        assertEquals(listOf("1", "2", "3"), LibraryStacks.stacks(books, GroupBy.SERIES).single().covers.titles())
    }

    @Test
    fun `folder stacks hold everything below them, and books loose in the Books folder come last`() {
        val books = listOf(
            book("f1", folder = listOf("Fiction")),
            book("f2", folder = listOf("Fiction", "Sci-fi")),
            book("m1", folder = listOf("Magazines")),
            book("loose"),
        )
        val stacks = LibraryStacks.stacks(books, GroupBy.FOLDER)
        assertEquals(listOf("Fiction", "Magazines", "<no FOLDER>"), stacks.names())
        assertEquals(listOf(2, 1, 1), stacks.map { it.count })
    }

    @Test
    fun `a similar folder name is not the same folder`() {
        val books = listOf(book("a", folder = listOf("Fiction")), book("b", folder = listOf("Fiction2")))
        assertEquals(listOf("Fiction", "Fiction2"), LibraryStacks.stacks(books, GroupBy.FOLDER).names())
    }

    @Test
    fun `opening a folder stack shows its own books and its subfolders as stacks`() {
        val books = listOf(
            book("f1", folder = listOf("Fiction")),
            book("s1", folder = listOf("Fiction", "Sci-fi")),
            book("s2", folder = listOf("Fiction", "Sci-fi", "Space")),
            book("m1", folder = listOf("Magazines")),
        )
        val fiction = LibraryStacks.stacks(books, GroupBy.FOLDER).first { it.name == StackName.Named("Fiction") }
        val inside = LibraryStacks.open(books, GroupBy.FOLDER, fiction.key)
        assertEquals(listOf("f1"), inside.books.titles())
        assertEquals(listOf("Sci-fi"), inside.stacks.names())
        assertEquals(2, inside.stacks.single().count)

        val scifi = LibraryStacks.open(books, GroupBy.FOLDER, inside.stacks.single().key)
        assertEquals(listOf("s1"), scifi.books.titles())
        assertEquals(listOf("Space"), scifi.stacks.names())
    }

    @Test
    fun `opening an author, series or collection stack shows just its books, and the last stack shows the ungrouped ones`() {
        val books = listOf(book("a", series = "S"), book("b", series = "S"), book("c"))
        val stacks = LibraryStacks.stacks(books, GroupBy.SERIES)
        assertEquals(listOf("a", "b"), LibraryStacks.open(books, GroupBy.SERIES, stacks.first().key).books.titles())
        assertEquals(emptyList<BookStack>(), LibraryStacks.open(books, GroupBy.SERIES, stacks.first().key).stacks)
        assertEquals(listOf("c"), LibraryStacks.open(books, GroupBy.SERIES, stacks.last().key).books.titles())
    }

    @Test
    fun `a stack that no longer exists opens empty`() {
        val inside = LibraryStacks.open(listOf(book("a", series = "S")), GroupBy.SERIES, "gone")
        assertEquals(emptyList<LibraryBook>(), inside.books)
        assertEquals(emptyList<BookStack>(), inside.stacks)
    }
}
