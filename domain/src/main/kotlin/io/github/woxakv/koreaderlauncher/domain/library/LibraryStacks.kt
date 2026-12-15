package io.github.woxakv.koreaderlauncher.domain.library

/** How the Library is gathered into Stacks. */
enum class GroupBy(val label: String) {
    NONE("None"),
    FOLDER("Folder"),
    AUTHOR("Author"),
    SERIES("Series"),
    COLLECTION("Collection"),
}

/**
 * A group of books, drawn as a few overlapping covers with its [name] and [count]. [key] says which
 * Stack it is, for [LibraryStacks.open]. [books] are in the order they were given.
 */
data class BookStack(
    val name: String,
    val key: String,
    val books: List<LibraryBook>,
    /** The last Stack, for books with no group (no series, no collection, loose in the Books folder). */
    val ungrouped: Boolean = false,
) {
    val count: Int get() = books.size

    /** The books whose covers sit on the Stack: the first few. */
    val covers: List<LibraryBook> get() = books.take(COVERS)

    companion object {
        const val COVERS = 3
    }
}

/** What is inside an open Stack: Stacks for its subfolders, then its own books. */
data class StackContents(val stacks: List<BookStack>, val books: List<LibraryBook>)

/** Gathers books into [BookStack]s. The books should already be in the order the covers should follow. */
object LibraryStacks {
    private const val UNGROUPED_KEY = "\u0001ungrouped"

    /** The top-level Stacks of [books] grouped [by], A to Z, with the ungrouped books' Stack last. */
    fun stacks(books: List<LibraryBook>, by: GroupBy): List<BookStack> = when (by) {
        GroupBy.NONE -> emptyList()
        GroupBy.FOLDER -> folderStacks(books, depth = 0, prefix = emptyList(), looseName = "Books folder")
        else -> namedStacks(books, by)
    }

    /** What the Stack with [key] holds; nothing if there is no such Stack any more. */
    fun open(books: List<LibraryBook>, by: GroupBy, key: String): StackContents = when (by) {
        GroupBy.NONE -> StackContents(emptyList(), emptyList())
        GroupBy.FOLDER -> openFolder(books, key)
        else -> StackContents(emptyList(), stacks(books, by).firstOrNull { it.key == key }?.books.orEmpty())
    }

    private fun openFolder(books: List<LibraryBook>, key: String): StackContents {
        if (key == UNGROUPED_KEY) return StackContents(emptyList(), books.filter { it.folder.isEmpty() })
        val path = key.split('/')
        val below = books.filter { it.folder.size >= path.size && it.folder.take(path.size) == path }
        if (below.isEmpty()) return StackContents(emptyList(), emptyList())
        return StackContents(
            stacks = folderStacks(below.filter { it.folder.size > path.size }, path.size, path, looseName = null),
            books = below.filter { it.folder.size == path.size },
        )
    }

    private fun folderStacks(books: List<LibraryBook>, depth: Int, prefix: List<String>, looseName: String?): List<BookStack> {
        val folders = books.filter { it.folder.size > depth }.groupBy { it.folder[depth] }
            .map { (name, inside) -> BookStack(name, (prefix + name).joinToString("/"), inside) }
            .sortedBy { it.name.lowercase() }
        val loose = books.filter { it.folder.size <= depth }
        return if (looseName != null && loose.isNotEmpty()) {
            folders + BookStack(looseName, UNGROUPED_KEY, loose, ungrouped = true)
        } else {
            folders
        }
    }

    private fun namedStacks(books: List<LibraryBook>, by: GroupBy): List<BookStack> {
        // Spellings of one name share a Stack; the first one seen is what it is called.
        val names = LinkedHashMap<String, String>()
        val members = LinkedHashMap<String, MutableList<LibraryBook>>()
        val none = mutableListOf<LibraryBook>()
        for (book in books) {
            val written = when (by) {
                GroupBy.AUTHOR -> book.authors
                GroupBy.SERIES -> listOfNotNull(book.series)
                GroupBy.COLLECTION -> book.collections
                else -> emptyList()
            }.filter { it.isNotBlank() }
            if (written.isEmpty()) none += book
            for (name in written) {
                val key = libraryNameKey(name)
                names.getOrPut(key) { name }
                val inside = members.getOrPut(key) { mutableListOf() }
                if (book !in inside) inside += book
            }
        }
        val stacks = members.map { (key, inside) -> BookStack(names.getValue(key), key, inside) }
            .sortedBy { it.name.lowercase() }
        val noneName = when (by) {
            GroupBy.AUTHOR -> "No author"
            GroupBy.SERIES -> "No series"
            else -> "No collection"
        }
        return if (none.isEmpty()) stacks else stacks + BookStack(noneName, UNGROUPED_KEY, none, ungrouped = true)
    }
}
