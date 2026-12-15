package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import io.github.woxakv.koreaderlauncher.core.error.AppError
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.lua.HistoryDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.FolderListing
import io.github.woxakv.koreaderlauncher.data.local.saf.FolderTree
import io.github.woxakv.koreaderlauncher.data.local.saf.GrantedFolders
import io.github.woxakv.koreaderlauncher.data.local.saf.KOREADER_ROOT_PATH
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedFile
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.library.BookFormat
import io.github.woxakv.koreaderlauncher.domain.library.BookHighlight
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/** How many of the most recently opened books have their sidecar read again on a return home. */
private const val RECENT_SIDECARS = 20

/**
 * A scan saves after each of these counts of books read, then after steps of [SAVE_STEP] books, or of a
 * quarter of the count once that is more.
 */
private val FIRST_SAVES = setOf(1, 4, 8)
private const val SAVE_STEP = 20

/**
 * The Books folder walk is the truth for which books exist. The book file is only read again when its
 * size or modification time changes. What KOReader knows ([KoreaderBookData]), including progress, is
 * layered over it, and when it was last opened comes from KOReader's `history.lua`, both on every
 * refresh.
 *
 * A singleton, so that what a refresh finds reaches widgets already collecting [books].
 */
@Singleton
class LibraryRepositoryImpl @Inject constructor(
    private val folders: GrantedFolders,
    private val historyDataSource: HistoryDataSource,
    private val store: LibraryIndexStore,
    private val detailsReader: BookDetailsReader,
    private val koreaderData: KoreaderBookData,
    private val storageAccess: StorageAccessRepository,
    private val dispatcherProvider: DispatcherProvider,
) : LibraryRepository {

    private val indexed = MutableStateFlow<List<IndexedBook>?>(null)
    private val loadMutex = Mutex()
    private val currentStatus = MutableStateFlow<LibraryStatus?>(null)

    /** Read with the index, and saved with it. */
    @Volatile
    private var scanned = false

    /** One scan at a time. */
    private val scanMutex = Mutex()

    /** Held for each change to the index, never for a whole scan. */
    private val indexMutex = Mutex()

    override val books: Flow<List<LibraryBook>> = flow {
        load()
        // The folders of a book are named from the Books folder down, so its path is read against that.
        val root = folders.tree(StorageTarget.BOOKS)?.let(::FolderListing)?.rootPath
        emitAll(indexed.filterNotNull().map { entries -> entries.map { toLibraryBook(it, root) } })
    }.flowOn(dispatcherProvider.io)

    override val status: Flow<LibraryStatus> = flow {
        publishStatus()
        emitAll(currentStatus.filterNotNull())
    }.flowOn(dispatcherProvider.io)

    override suspend fun refresh(): Try<Unit> = scanMutex.withLock {
        attempt {
            publishStatus()
            val tree = folders.tree(StorageTarget.BOOKS)
            if (tree == null) update { emptyList() } else scan(tree)
            // A grant with no tree, such as one on an SD card, has been looked at all it can be.
            setScanned(storageAccess.hasAccess(StorageTarget.BOOKS))
            // The only scan has finished, so every cover it still wants is in the index.
            indexMutex.withLock { store.deleteCoversNotIn(load()) }
        }
    }

    override suspend fun refreshReading(): Try<Unit> = attempt {
        publishStatus()
        // Reading changes the books just read; the others wait for the next refresh().
        reread(folders.tree(StorageTarget.BOOKS), readCache = false) { books ->
            books.filter { it.lastOpened != null }.sortedByDescending { it.lastOpened }.take(RECENT_SIDECARS)
        }
    }

    private suspend fun attempt(block: suspend () -> Unit): Try<Unit> = withContext(dispatcherProvider.io) {
        try {
            block()
            Try.Success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            Try.Failure(toError(throwable))
        }
    }

    /** Changes the index, saving and publishing it only if it is different. */
    private suspend fun update(change: suspend (List<IndexedBook>) -> List<IndexedBook>) = indexMutex.withLock {
        val current = load()
        val changed = change(current)
        if (changed != current) {
            store.write(changed, scanned)
            indexed.value = changed
        }
    }

    private suspend fun setScanned(value: Boolean) {
        indexMutex.withLock {
            val books = load()
            if (scanned != value) {
                store.write(books, value)
                scanned = value
            }
        }
        publishStatus()
    }

    private suspend fun publishStatus() {
        load()
        currentStatus.value = LibraryStatus(
            booksAccess = storageAccess.hasAccess(StorageTarget.BOOKS),
            koreaderAccess = storageAccess.hasAccess(StorageTarget.KOREADER),
            scanned = scanned,
        )
    }

    private suspend fun load(): List<IndexedBook> = loadMutex.withLock {
        indexed.value ?: withContext(dispatcherProvider.io) {
            scanned = store.readScanned()
            store.read()
        }.also { indexed.value = it }
    }

    /**
     * Brings the index up to date with the Books folder: drops removed books, then reads new and
     * changed files, saving them in batches, then re-reads what KOReader says about every book.
     */
    private suspend fun scan(tree: FolderTree) {
        val listing = FolderListing(tree)
        val unlisted = mutableListOf<String>()
        // The Books folder itself must be listable; its subfolders fail one by one.
        val files = bookFiles(listing, listing.rootPath, listing.children(listing.rootPath), unlisted)
        val uris = files.associate { (path, file) -> path to file.uri }
        update { books ->
            books.mapNotNull { book ->
                val uri = uris[book.path]
                when {
                    uri != null -> book.copy(uri = uri)
                    // A folder that couldn't be listed says nothing about what is in it.
                    unlisted.any { book.path.startsWith("$it/") } -> book
                    else -> null
                }
            }
        }

        val known = load().associateBy { it.path }
        val changed = files.filterNot { (path, file) ->
            val old = known[path]
            old != null && old.detailsRead && old.size == file.size && old.modified == file.lastModified
        }
        if (changed.isNotEmpty()) read(changed, listing)
        // A new look: KOReader may have written while the files were read.
        reread(tree, readCache = true) { it }
    }

    private suspend fun read(files: List<Pair<String, ListedFile>>, listing: FolderListing) {
        // Recently opened books first, then the most recently added: what widgets show soonest.
        val opened = openedTimes().orEmpty()
        val queue = files.sortedWith(
            compareByDescending<Pair<String, ListedFile>> { (path, _) -> opened[path] ?: Long.MIN_VALUE }
                .thenByDescending { (_, file) -> file.lastModified },
        )
        val look = look(listing, readCache = true)
        val batch = mutableListOf<IndexedBook>()
        var nextSave = SAVE_STEP
        try {
            queue.forEachIndexed { position, (path, file) ->
                currentCoroutineContext().ensureActive()
                batch += index(path, file, listing).copy(lastOpened = opened[path])
                val count = position + 1
                if (count in FIRST_SAVES) save(batch, look)
                if (count == nextSave) {
                    save(batch, look)
                    // Each save rewrites the whole index, so the steps grow with it.
                    nextSave += maxOf(SAVE_STEP, count / 4)
                }
            }
        } finally {
            // Also when cancelled, so that the next scan carries on from here.
            withContext(NonCancellable) { save(batch, look) }
        }
    }

    /** Puts [batch], with what KOReader says about it, into the index and empties it. */
    private suspend fun save(batch: MutableList<IndexedBook>, look: KoreaderBookData.Look) {
        if (batch.isEmpty()) return
        val before = load().associateBy { it.path }
        val read = look.addTo(
            batch.map { book ->
                val old = before[book.path] ?: return@map book
                // The sidecar outlives a new version of the file; the cache's row doesn't.
                book.copy(koreader = old.koreader.copy(cache = BookMetadata(), cachedPages = null))
            },
        )
        update { books ->
            val merged = books.associateByTo(LinkedHashMap()) { it.path }
            read.forEach { book ->
                val current = merged[book.path]
                merged[book.path] = if (current == null) {
                    book
                } else {
                    book.copy(
                        lastOpened = current.lastOpened,
                        koreader = newer(current, before[book.path], book, readCache = true),
                    )
                }
            }
            merged.values.toList()
        }
        batch.clear()
    }

    /**
     * Re-reads the history, and what KOReader says about the books [which] picks, as one change to
     * the index. The reading is done without holding the index, so that a scan and this don't wait
     * for each other. Without a [booksTree] only the history is read.
     */
    private suspend fun reread(
        booksTree: FolderTree?,
        readCache: Boolean,
        which: (List<IndexedBook>) -> List<IndexedBook>,
    ) {
        val before = load().associateBy { it.path }
        val picked = which(withHistory(before.values.toList()))
        val read = booksTree?.let { look(FolderListing(it), readCache).addTo(picked) }
            .orEmpty()
            .associateBy { it.path }
        update { current ->
            withHistory(current).map { book ->
                val fresh = read[book.path] ?: return@map book
                book.copy(koreader = newer(book, before[book.path], fresh, readCache))
            }
        }
    }

    /**
     * What to keep of KOReader's word on a book that was [read] starting from [before]. If [current]
     * changed meanwhile, that was read later, except for a cache this read didn't look at.
     */
    private fun newer(current: IndexedBook, before: IndexedBook?, read: IndexedBook, readCache: Boolean) = when {
        current.koreader == before?.koreader -> read.koreader
        !readCache -> current.koreader
        else -> current.koreader.copy(cache = read.koreader.cache, cachedPages = read.koreader.cachedPages)
    }

    private suspend fun look(booksListing: FolderListing, readCache: Boolean): KoreaderBookData.Look {
        val koreader = folders.tree(StorageTarget.KOREADER)?.let(::FolderListing)
        return koreaderData.look(booksListing, koreader, readCache)
    }

    /** The books among [children] of [folder] and below. Subfolders that fail to list go to [unlisted]. */
    private fun bookFiles(
        listing: FolderListing,
        folder: String,
        children: Collection<ListedFile>,
        unlisted: MutableList<String>,
    ): List<Pair<String, ListedFile>> =
        children
            // Hidden files and folders, such as macOS's "._" companions, are not the user's books.
            .filterNot { it.name.startsWith('.') }
            .flatMap { file ->
                val path = "$folder/${file.name}"
                when {
                    // A sidecar folder holds KOReader's notes about a book, not books.
                    file.isDirectory -> if (file.name.endsWith(".sdr")) {
                        emptyList()
                    } else {
                        runCatching { listing.children(path) }
                            .onFailure { unlisted += path }
                            .getOrNull()
                            ?.let { bookFiles(listing, path, it, unlisted) }
                            .orEmpty()
                    }
                    BookFormat.of(file.name) != null -> listOf(path to file)
                    else -> emptyList()
                }
            }

    private fun index(path: String, file: ListedFile, listing: FolderListing): IndexedBook {
        val details = runCatching { detailsReader.read(file.name) { listing.open(file) } }.getOrNull()
        val cover = details?.coverBytes?.let { bytes ->
            runCatching { store.saveCover(path, file.size, file.lastModified, bytes) }.getOrNull()
        }
        return IndexedBook(
            path = path,
            uri = file.uri,
            size = file.size,
            modified = file.lastModified,
            detailsRead = details != null,
            title = details?.title,
            cover = cover,
            authors = details?.authors.orEmpty(),
            series = details?.series,
            seriesNumber = details?.seriesNumber,
        )
    }

    /** [books] with the dates of KOReader's history; as they were if it can't be read. */
    private suspend fun withHistory(books: List<IndexedBook>): List<IndexedBook> {
        if (folders.tree(StorageTarget.KOREADER) == null) {
            return books.map { it.copy(lastOpened = null, collections = emptyList()) }
        }
        val opened = openedTimes()
        val members = collectionsByPath()
        return books.map { book ->
            book.copy(
                lastOpened = if (opened != null) opened[book.path] else book.lastOpened,
                collections = members?.get(book.path).orEmpty().takeIf { members != null } ?: book.collections,
            )
        }
    }

    /** Collection names for each book path. Null if there is no collection file to be read. */
    private suspend fun collectionsByPath(): Map<String, List<String>>? {
        val tree = folders.tree(StorageTarget.KOREADER) ?: return null
        val collections = runCatching {
            val listing = FolderListing(tree)
            listing.find("$KOREADER_ROOT_PATH/settings/collection.lua")
                ?.let { listing.open(it) }
                ?.use { historyDataSource.readCollections(it) }
        }.getOrNull()
        currentCoroutineContext().ensureActive()
        return collections?.entries
            ?.flatMap { (name, files) -> files.map { it to name } }
            ?.groupBy({ it.first }, { it.second })
    }

    /** When each path was last opened, in epoch seconds. Null if there is no history to be read. */
    private suspend fun openedTimes(): Map<String, Long>? {
        val tree = folders.tree(StorageTarget.KOREADER) ?: return null
        // A missing or half-written history says nothing.
        val history = runCatching {
            val listing = FolderListing(tree)
            listing.find("$KOREADER_ROOT_PATH/history.lua")
                ?.let { listing.open(it) }
                ?.use { historyDataSource.readHistory(it) }
        }.getOrNull()
        currentCoroutineContext().ensureActive()
        // Reversed, so the newest entry for a path is the one that stays.
        return history?.asReversed()?.associate { it.file to it.time }
    }

    private fun toLibraryBook(book: IndexedBook, root: String?): LibraryBook {
        val metadata = book.metadata()
        val reading = book.koreader.reading
        return LibraryBook(
            path = book.path,
            contentUri = book.uri,
            folder = foldersBelow(root, book.path),
            title = metadata.title,
            lastOpened = book.lastOpened?.let(Instant::ofEpochSecond),
            collections = book.collections,
            rating = reading.rating,
            highlights = reading.highlights.map { BookHighlight(it.text, it.note) },
            coverPath = (book.koreader.customCover ?: book.cover)?.let(store::coverPath),
            // A folder that doesn't know a file's time reports 0.
            modified = book.modified.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
            progress = reading.progress,
            finished = reading.finished,
            authors = metadata.authors,
            series = metadata.series,
            seriesNumber = metadata.seriesNumber,
            pageCount = reading.pages ?: book.koreader.cachedPages,
        )
    }

    private fun toError(throwable: Throwable): AppError = when (throwable) {
        is SecurityException -> KoreaderError.PermissionNotGranted
        else -> KoreaderError.Unknown(throwable.message ?: throwable.toString())
    }

    /** The folders between [root] and the file at [path], outermost first; none for a path outside [root]. */
    private fun foldersBelow(root: String?, path: String): List<String> {
        if (root == null || !path.startsWith("$root/")) return emptyList()
        return path.removePrefix("$root/").split('/').dropLast(1).filter { it.isNotEmpty() }
    }
}
