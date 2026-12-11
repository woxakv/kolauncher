package io.github.woxakv.koreaderlauncher.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.db.BookStatsDto
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsDatabaseCopier
import io.github.woxakv.koreaderlauncher.data.local.db.StatisticsSqliteDataSource
import io.github.woxakv.koreaderlauncher.data.local.epub.EpubCoverDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.BookProgressDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.BookSidecar
import io.github.woxakv.koreaderlauncher.data.local.lua.HistoryDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.LuaParseException
import io.github.woxakv.koreaderlauncher.data.local.lua.ReaderSettingsDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.PartialMd5DataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.SidecarLocator
import io.github.woxakv.koreaderlauncher.data.local.saf.StorageAccessLocalDataSource
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

import java.io.File
import java.io.IOException

class CurrentBookRepositoryImplTest {

    // Mirrors the private constants in CurrentBookRepositoryImpl.
    private val statsPath = "/storage/emulated/0/koreader/settings/statistics.sqlite3"
    private val settingsPath = "/storage/emulated/0/koreader/settings.reader.lua"
    private val bookPath = "/storage/emulated/0/Books/Foo.epub"

    private val storageAccessLocalDataSource = mockk<StorageAccessLocalDataSource>()
    private val koreaderFileResolver = mockk<KoreaderFileResolver>()
    private val readerSettingsDataSource = mockk<ReaderSettingsDataSource>()
    private val historyDataSource = mockk<HistoryDataSource>()
    private val statisticsDatabaseCopier = mockk<StatisticsDatabaseCopier>()
    private val statisticsSqliteDataSource = mockk<StatisticsSqliteDataSource>()
    private val epubCoverDataSource = mockk<EpubCoverDataSource>()
    private val bookProgressDataSource = mockk<BookProgressDataSource>()
    private val libraryBooks = MutableStateFlow<List<LibraryBook>>(emptyList())
    private val library = mockk<LibraryRepository> {
        every { books } returns libraryBooks
        coEvery { refreshReading() } returns Try.Success(Unit)
    }

    /** Where the partial MD5s are kept. */
    private val storedHashes = mutableMapOf<String, String>()
    private val hashPreferences = mockk<SharedPreferences> {
        every { getString(any(), any()) } answers { storedHashes[firstArg()] }
        every { edit() } returns mockk {
            val editor = this
            every { putString(any(), any()) } answers { editor.also { storedHashes[firstArg()] = secondArg() } }
            every { apply() } returns Unit
        }
    }
    private val context = mockk<Context> {
        every { getSharedPreferences(any(), any()) } returns hashPreferences
    }

    private val repository = CurrentBookRepositoryImpl(
        storageAccessLocalDataSource,
        koreaderFileResolver,
        readerSettingsDataSource,
        historyDataSource,
        statisticsDatabaseCopier,
        statisticsSqliteDataSource,
        epubCoverDataSource,
        bookProgressDataSource,
        SidecarLocator(koreaderFileResolver, PartialMd5DataSource(context)),
        library,
    )

    private val koreaderRoot = mockk<DocumentFile>(relaxed = true)
    private val booksRoot = mockk<DocumentFile>(relaxed = true)
    private val statsDocumentFile = mockk<DocumentFile>(relaxed = true)
    private val settingsDocumentFile = mockk<DocumentFile>(relaxed = true)
    private val epubDocumentFile = mockk<DocumentFile>(relaxed = true)
    private val sidecarDocumentFile = mockk<DocumentFile>(relaxed = true)
    // KOReader's default location: beside the book.
    private val sidecarPath = "/storage/emulated/0/Books/Foo.sdr/metadata.epub.lua"
    private val docSettingsSidecarPath =
        "/storage/emulated/0/koreader/docsettings/storage/emulated/0/Books/Foo.sdr/metadata.epub.lua"
    private val hashDocSettingsPath = "/storage/emulated/0/koreader/hashdocsettings"
    // The original file's own (tree-scoped) SAF URI - not a copy, so
    // KOReader can find the reading-position sidecar next to the real file.
    private val epubUri = mockk<Uri>(relaxed = true)
    private val dbFile = File("fake_stats_cache_for_test.sqlite3")
    // withCachedDatabase() takes the copy+read block as a parameter rather
    // than returning a File directly, so the mock has to capture that block
    // and invoke it with dbFile to exercise the same downstream stats/cover
    // logic these tests were already exercising against copyToCache()'s
    // returned file.
    private val cachedDatabaseBlockSlot = slot<suspend (File) -> Any?>()

    private val bookStats = BookStatsDto(
        id = 2L,
        title = "L'Attentat",
        authors = "Yasmina Khadra",
        lastOpen = 1786395275L,
        pages = 364,
        totalReadTime = 8688L,
        totalReadPages = 148,
    )

    @Before
    fun setUp() {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns "content://tree/primary:koreader"
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns "content://tree/primary:Books"
        every { storageAccessLocalDataSource.resolveGrantedRoot("content://tree/primary:koreader") } returns koreaderRoot
        every { storageAccessLocalDataSource.resolveGrantedRoot("content://tree/primary:Books") } returns booksRoot
        // Anything not stubbed below does not exist, including every other sidecar location.
        every { koreaderFileResolver.resolve(any(), any()) } returns null
        every { koreaderFileResolver.resolve(koreaderRoot, statsPath) } returns statsDocumentFile
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase(statsDocumentFile, any(), any(), capture(cachedDatabaseBlockSlot))
        } coAnswers {
            cachedDatabaseBlockSlot.captured(dbFile)
        }
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns listOf(bookStats)
        coEvery { statisticsSqliteDataSource.getMaxPageRead(dbFile, 2L) } returns 176
        coEvery { statisticsSqliteDataSource.getRecentPace(dbFile, any(), any()) } returns (0L to 0)
        every { koreaderFileResolver.resolve(koreaderRoot, settingsPath) } returns settingsDocumentFile
        coEvery { readerSettingsDataSource.readLastFile(settingsDocumentFile) } returns bookPath
        every { koreaderFileResolver.resolve(booksRoot, bookPath) } returns epubDocumentFile
        // The epub's own title now drives which stats row is picked, so every
        // test needs it stubbed; tests that care override it below.
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        every { epubDocumentFile.uri } returns epubUri
        every { epubUri.toString() } returns "content://com.android.externalstorage.documents/tree/primary%3ABooks/document/primary%3ABooks%2FFoo.epub"
    }

    @Test
    fun `happy path pairs stats with a matching cover`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertEquals("Yasmina Khadra", book.author)
        assertEquals(176, book.progress.currentPage)
        assertEquals(364, book.progress.totalPages)
        assertArrayEquals(byteArrayOf(1, 2, 3), book.coverImageBytes)
        assertEquals(epubUri.toString(), book.bookContentUriString)
    }

    @Test
    fun `the Library's cover, a custom one included, wins over the cover inside the file`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        val custom = File.createTempFile("custom-cover", ".jpg").apply { writeBytes(byteArrayOf(9, 8, 7)); deleteOnExit() }
        libraryBooks.value = listOf(LibraryBook(path = bookPath, contentUri = "content://x", coverPath = custom.path))

        val book = (repository.getCurrentBook() as Try.Success).value

        assertArrayEquals(byteArrayOf(9, 8, 7), book.coverImageBytes)
        coVerify { library.refreshReading() }
    }

    @Test
    fun `the cover inside the file stands in for a book the Library has no cover for`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        libraryBooks.value = listOf(LibraryBook(path = bookPath, contentUri = "content://x", coverPath = null))

        val book = (repository.getCurrentBook() as Try.Success).value

        assertArrayEquals(byteArrayOf(1, 2, 3), book.coverImageBytes)
    }

    @Test
    fun `percent_finished from the sidecar overrides maxPageRead as the current page`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        // 0.5 * 364 pages = 182, not the maxPageRead-derived 176.
        assertEquals(182, book.progress.currentPage)
        assertEquals(364, book.progress.totalPages)
    }

    @Test
    fun `sidecar readable but missing percent_finished falls back to maxPageRead`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar()

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `sidecar not resolvable falls back to maxPageRead`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns null

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals(176, book.progress.currentPage)
        coVerify(exactly = 0) { bookProgressDataSource.read(any()) }
    }

    @Test
    fun `no Books grant falls back to maxPageRead for current page too`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns null

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals(176, book.progress.currentPage)
        coVerify(exactly = 0) { bookProgressDataSource.read(any()) }
    }

    @Test
    fun `title mismatch yields stats without a cover but keeps the open-in-KOReader URI`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "A Completely Different Book"
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertNull(book.coverImageBytes)
        assertEquals(epubUri.toString(), book.bookContentUriString)
        coVerify(exactly = 0) { epubCoverDataSource.extractCoverBytes(any()) }
        // The open book and the fallback stats row are not the same book, so
        // scaling one's percent_finished by the other's page count would be
        // exactly the cross-contamination this guard exists to prevent:
        // maxPageRead, not 0.5 * 364 = 182.
        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `no Books grant yields stats without a cover or an open-in-KOReader URI`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns null

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertNull(book.coverImageBytes)
        assertNull(book.bookContentUriString)
        coVerify(exactly = 0) { epubCoverDataSource.extractTitle(any()) }
    }

    @Test
    fun `a book inside another app's private storage gets an explanatory note, not a failed lookup`() = runBlocking {
        val privatePath = "/storage/emulated/0/Android/data/org.koreader.launcher/files/Foo.epub"
        coEvery { readerSettingsDataSource.readLastFile(settingsDocumentFile) } returns privatePath

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertNull(book.coverImageBytes)
        assertNull(book.bookContentUriString)
        assertTrue(book.bookAccessNote?.contains("private app folder") == true)
        // The doomed SAF lookup is skipped entirely rather than attempted and failing.
        coVerify(exactly = 0) { koreaderFileResolver.resolve(booksRoot, any()) }
    }

    @Test
    fun `missing koreader grant fails with PermissionNotGranted`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        val result = repository.getCurrentBook()

        assertEquals(Try.Failure(KoreaderError.PermissionNotGranted), result)
    }

    @Test
    fun `empty book table fails with NoBookFound`() = runBlocking {
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns emptyList()

        val result = repository.getCurrentBook()

        assertEquals(Try.Failure(KoreaderError.NoBookFound), result)
    }

    @Test
    fun `picks the stats row matching the open book, not the most recently opened one`() = runBlocking {
        val moreRecentOtherBook = BookStatsDto(
            id = 9L,
            title = "Some Other Book",
            authors = "Someone Else",
            lastOpen = 1786400000L,
            pages = 2989,
            totalReadTime = 100L,
            totalReadPages = 10,
        )
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns
            listOf(moreRecentOtherBook, bookStats)
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertEquals("Yasmina Khadra", book.author)
        assertEquals(364, book.progress.totalPages)
        // 0.5 scaled by the matched book's 364 pages, not the newer row's 2989.
        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `no matching stats row falls back to the most recent one with maxPageRead`() = runBlocking {
        val moreRecentOtherBook = BookStatsDto(
            id = 9L,
            title = "Some Other Book",
            authors = "Someone Else",
            lastOpen = 1786400000L,
            pages = 2989,
            totalReadTime = 100L,
            totalReadPages = 10,
        )
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns
            listOf(moreRecentOtherBook, bookStats)
        coEvery { statisticsSqliteDataSource.getMaxPageRead(dbFile, 9L) } returns 42
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "A Completely Different Book"
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("Some Other Book", book.title)
        assertEquals(2989, book.progress.totalPages)
        // maxPageRead, not 0.5 * 2989 - the sidecar percent belongs to a
        // different book than the fallback stats row.
        assertEquals(42, book.progress.currentPage)
        assertNull(book.coverImageBytes)
    }

    @Test
    fun `book marked complete in its sidecar fails with NoBookFound instead of a stale card`() = runBlocking {
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(status = "complete")

        val result = repository.getCurrentBook()

        assertEquals(Try.Failure(KoreaderError.NoBookFound), result)
    }

    @Test
    fun `book marked on hold in its sidecar fails with NoBookFound instead of a stale card`() = runBlocking {
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(status = "on_hold")

        val result = repository.getCurrentBook()

        assertEquals(Try.Failure(KoreaderError.NoBookFound), result)
    }

    @Test
    fun `sidecar with a summary table but no status key behaves as before this step`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar()

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `sidecar with no summary table at all behaves as before this step`() = runBlocking {
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns null

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals("L'Attentat", book.title)
        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `duplicate titles resolve to the first row in last_open order`() = runBlocking {
        val staleDuplicate = BookStatsDto(
            id = 7L,
            title = "L'Attentat",
            authors = "Yasmina Khadra",
            lastOpen = 1000L,
            pages = 999,
            totalReadTime = 10L,
            totalReadPages = 1,
        )
        // Same normalized title, two distinct rows - the newer one wins simply
        // by coming first in last_open DESC order. Accepted limitation: titles
        // are the only identity available to match on.
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns
            listOf(bookStats, staleDuplicate)
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns "L'Attentat"
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns byteArrayOf(1, 2, 3)

        val result = repository.getCurrentBook()

        assertTrue(result is Try.Success)
        val book = (result as Try.Success).value
        assertEquals(364, book.progress.totalPages)
        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `retry after SQLiteException forces a real copy regardless of the caller's forceRefresh`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        for (callerForceRefresh in listOf(false, true)) {
            val forceRefreshArgs = mutableListOf<Boolean>()
            coEvery {
                statisticsDatabaseCopier.withCachedDatabase<Any?>(statsDocumentFile, any(), any(), any())
            } coAnswers {
                forceRefreshArgs += arg<Boolean>(2)
                // A mock rather than a real instance: android.jar's stub
                // constructor throws in a plain (non-Robolectric) JVM test.
                if (forceRefreshArgs.size == 1) throw mockk<SQLiteException>(relaxed = true)
                arg<suspend (File) -> Any?>(3).invoke(dbFile)
            }

            val result = repository.getCurrentBook(forceRefresh = callerForceRefresh)

            assertTrue(result.toString(), result is Try.Success)
            assertEquals(listOf(callerForceRefresh, true), forceRefreshArgs)
        }
    }

    @Test
    fun `a successful first attempt passes the caller's forceRefresh through unchanged`() = runBlocking {
        val forceRefreshArgs = mutableListOf<Boolean>()
        coEvery {
            statisticsDatabaseCopier.withCachedDatabase<Any?>(statsDocumentFile, any(), any(), any())
        } coAnswers {
            forceRefreshArgs += arg<Boolean>(2)
            arg<suspend (File) -> Any?>(3).invoke(dbFile)
        }

        repository.getCurrentBook()
        repository.getCurrentBook(forceRefresh = true)

        assertEquals(listOf(false, true), forceRefreshArgs)
    }

    @Test
    fun `progress is read from a sidecar kept in KOReader's docsettings folder`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `progress is read from a sidecar filed under the book's partial MD5`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        stubHashedSidecar()
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a hashed sidecar marked complete hides the book`() = runBlocking {
        stubHashedSidecar()
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(status = "complete")

        assertEquals(Try.Failure(KoreaderError.NoBookFound), repository.getCurrentBook())
    }

    // Accepted limitation: hashing reads the book, which only the Books grant allows.
    @Test
    fun `a hashed sidecar is not found without the Books grant`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns null
        stubHashedSidecar()
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns
            BookSidecar(status = "complete", percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(176, book.progress.currentPage)
    }

    @Test
    fun `an unchanged book is hashed once, and again after it changes`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        every { epubDocumentFile.length() } returns 5000L
        every { epubDocumentFile.lastModified() } returns 1_000L
        stubHashedSidecar()
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        repository.getCurrentBook()
        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
        verify(exactly = 1) { context.contentResolver.openInputStream(epubUri) }

        every { epubDocumentFile.lastModified() } returns 2_000L
        repository.getCurrentBook()

        verify(exactly = 2) { context.contentResolver.openInputStream(epubUri) }
    }

    /** [sidecarDocumentFile] filed under the partial MD5 of the book's bytes. */
    private fun stubHashedSidecar() {
        every { koreaderFileResolver.resolve(koreaderRoot, hashDocSettingsPath) } returns mockk(relaxed = true)
        // 5000 bytes: samples at offsets 0, 1024 and 4096; hash computed outside this codebase.
        every { context.contentResolver.openInputStream(epubUri) } answers {
            ByteArray(5000) { (it % 251).toByte() }.inputStream()
        }
        every {
            koreaderFileResolver.resolve(
                koreaderRoot,
                "$hashDocSettingsPath/e7/e77dcca7f22a949ae8492c260ca19f32.sdr/metadata.epub.lua",
            )
        } returns sidecarDocumentFile
    }

    @Test
    fun `a docsettings sidecar gives progress with only the KOReader grant`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns null
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(title = "L'Attentat", percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a docsettings sidecar marked complete hides the book with only the KOReader grant`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.BOOKS) } returns null
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(status = "complete")

        assertEquals(Try.Failure(KoreaderError.NoBookFound), repository.getCurrentBook())
    }

    @Test
    fun `of two sidecars left by a changed setting, the most recently written one wins`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        val stale = mockk<DocumentFile>(relaxed = true)
        every { stale.lastModified() } returns 1_000L
        every { sidecarDocumentFile.lastModified() } returns 2_000L
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns stale
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a location whose lookup throws does not discard a copy found elsewhere`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } throws IllegalStateException("provider gone")
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a book that cannot be hashed does not discard a copy found elsewhere`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        every { koreaderFileResolver.resolve(koreaderRoot, hashDocSettingsPath) } returns mockk(relaxed = true)
        every { context.contentResolver.openInputStream(epubUri) } throws IOException("read failed")
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a corrupt newest sidecar falls back to the next newest copy`() = runBlocking {
        coEvery { epubCoverDataSource.extractCoverBytes(epubDocumentFile) } returns null
        val corrupt = mockk<DocumentFile>(relaxed = true)
        every { corrupt.lastModified() } returns 2_000L
        every { sidecarDocumentFile.lastModified() } returns 1_000L
        every { koreaderFileResolver.resolve(booksRoot, sidecarPath) } returns corrupt
        every { koreaderFileResolver.resolve(koreaderRoot, docSettingsSidecarPath) } returns sidecarDocumentFile
        coEvery { bookProgressDataSource.read(corrupt) } throws LuaParseException("corrupt")
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns BookSidecar(percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals(182, book.progress.currentPage)
    }

    @Test
    fun `a book whose file yields no title is matched by the sidecar's title`() = runBlocking {
        val pdfPath = "/storage/emulated/0/Books/Foo.pdf"
        val moreRecentOtherBook = bookStats.copy(id = 9L, title = "Some Other Book")
        coEvery { readerSettingsDataSource.readLastFile(settingsDocumentFile) } returns pdfPath
        every { koreaderFileResolver.resolve(booksRoot, pdfPath) } returns epubDocumentFile
        every {
            koreaderFileResolver.resolve(booksRoot, "/storage/emulated/0/Books/Foo.sdr/metadata.pdf.lua")
        } returns sidecarDocumentFile
        coEvery { epubCoverDataSource.extractTitle(epubDocumentFile) } returns null
        coEvery { statisticsSqliteDataSource.getRecentBookStats(dbFile, any()) } returns
            listOf(moreRecentOtherBook, bookStats)
        coEvery { bookProgressDataSource.read(sidecarDocumentFile) } returns
            BookSidecar(title = "L'Attentat", percentFinished = 0.5)

        val book = (repository.getCurrentBook() as Try.Success).value

        assertEquals("L'Attentat", book.title)
        assertEquals(182, book.progress.currentPage)
    }
}
