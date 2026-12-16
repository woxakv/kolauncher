package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** One author or series of the Library: its commonest spelling, and how many books have it. */
data class LibraryName(val name: String, val bookCount: Int)

/** Everything a widget can be limited to, each list by name. */
data class LibraryNames(
    val authors: List<LibraryName> = emptyList(),
    val series: List<LibraryName> = emptyList(),
    /** KOReader collections that hold at least one book of the Library. */
    val collections: List<LibraryName> = emptyList(),
    /** Why [authors] is empty; null when it isn't, or before anything is known. */
    val noAuthorsReason: Notice? = null,
    /** The same for [series]. */
    val noSeriesReason: Notice? = null,
    /** The same for [collections]. */
    val noCollectionsReason: Notice? = null,
    /** Every folder of the Books folder that holds books, as its path from there (`Fiction/Sci-fi`); a folder counts the books below it. */
    val folders: List<LibraryName> = emptyList(),
    /** The same for [folders]. */
    val noFoldersReason: Notice? = null,
)

/** Which authors and series are there to pick, as far as the Library has been indexed. */
class GetLibraryNamesUseCase(private val library: LibraryRepository) {

    operator fun invoke(): Flow<LibraryNames> = combine(library.books, library.status) { books, status ->
        val authors = names(books.map { it.authors })
        val series = names(books.map { listOfNotNull(it.series) })
        val collections = names(books.map { it.collections })
        val folders = folderNames(books)
        LibraryNames(
            authors = authors,
            series = series,
            collections = collections,
            noAuthorsReason = if (authors.isEmpty()) reason(status, Notice.NoAuthors) else null,
            noSeriesReason = if (series.isEmpty()) reason(status, Notice.NoSeries) else null,
            noCollectionsReason = if (collections.isEmpty()) collectionsReason(status) else null,
            folders = folders,
            noFoldersReason = if (folders.isEmpty()) reason(status, Notice.NoFolders) else null,
        )
    }.distinctUntilChanged()

    private fun folderNames(books: List<LibraryBook>): List<LibraryName> {
        val counts = books.flatMap { book -> book.folder.indices.map { book.folder.take(it + 1).joinToString("/") } }
            .groupingBy { it }
            .eachCount()
        return searchByLabel(counts.map { LibraryName(it.key, it.value) }, query = "") { it.name }
    }

    /** Names come from the Books folder, so KOReader access isn't what is missing here. */
    private fun reason(status: LibraryStatus, none: Notice): Notice = when {
        !status.booksAccess -> Notice.AllowBooksAccess
        !status.scanned -> Notice.StillScanning
        else -> none
    }

    private fun collectionsReason(status: LibraryStatus): Notice = when {
        !status.booksAccess -> Notice.AllowBooksAccess
        !status.koreaderAccess -> Notice.CollectionsNeedKoreader
        !status.scanned -> Notice.StillScanning
        else -> Notice.NoCollections
    }

    /** [namesPerBook] holds one list for each book. */
    private fun names(namesPerBook: List<List<String>>): List<LibraryName> {
        val spellings = namesPerBook.flatMap { names -> names.distinct() }.groupingBy { it }.eachCount()
        val counts = namesPerBook.flatMap { names -> names.map(::libraryNameKey).distinct() }
            .groupingBy { it }
            .eachCount()
        val entries = spellings.entries.groupBy { libraryNameKey(it.key) }.map { (key, written) ->
            // Equally common spellings are settled by the spelling itself, so the choice is stable.
            val commonest = written.sortedBy { it.key }.maxBy { it.value }
            LibraryName(commonest.key, counts.getValue(key))
        }
        return searchByLabel(entries, query = "") { it.name }
    }
}
