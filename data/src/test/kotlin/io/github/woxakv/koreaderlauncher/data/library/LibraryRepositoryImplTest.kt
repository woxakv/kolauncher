package io.github.woxakv.koreaderlauncher.data.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class LibraryRepositoryImplTest {

    @get:Rule
    val indexDirectory = TemporaryFolder()

    private val booksPath = "/storage/emulated/0/Books"
    private val books = FakeFolderTree(booksPath)
    private val koreader = FakeFolderTree("/storage/emulated/0/koreader")
    private val folders = FakeGrantedFolders(books, koreader)

    private val repository by lazy { newRepository() }

    private fun newRepository() = libraryRepository(folders, indexDirectory.root)

    private fun refreshed(): List<LibraryBook> = runBlocking {
        assertTrue(repository.refresh() is Try.Success)
        repository.books.first()
    }

    private fun history(vararg opened: Pair<String, Long>) {
        val entries = opened.joinToString { (path, time) -> """{ time = $time, file = "$booksPath/$path" }""" }
        koreader.put("history.lua", "return { $entries }")
    }

    private fun sidecar(percent: Double? = null, status: String? = null, pages: Int? = null): String {
        val fields = listOfNotNull(
            percent?.let { "percent_finished = $it" },
            status?.let { """summary = { status = "$it" }""" },
            pages?.let { "doc_pages = $it" },
        )
        return "return { ${fields.joinToString()} }"
    }

    private fun png(width: Int, height: Int): ByteArray = ByteArrayOutputStream().use { out ->
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out)
        out.toByteArray()
    }

    @Test
    fun `lists book files in the Books folder and its subfolders`() {
        books.put("One.epub", epub("One"))
        books.put("Series/Deeper/Two.PDF")
        listOf("mobi", "azw3", "fb2", "cbz", "cbr", "djvu").forEach { books.put("other/$it.$it") }

        val found = refreshed()

        val expected = listOf("One.epub", "Series/Deeper/Two.PDF") +
            listOf("azw3", "cbr", "cbz", "djvu", "fb2", "mobi").map { "other/$it.$it" }
        assertEquals(expected.map { "$booksPath/$it" }.sorted(), found.map { it.path }.sorted())
        assertEquals(books.uriOf("One.epub"), found.single { it.path.endsWith("One.epub") }.contentUri)
    }

    @Test
    fun `ignores other files, hidden files and sidecar folders`() {
        books.put("notes.txt")
        books.put("cover.jpg")
        books.put("._Mac.epub")
        books.put(".trash/Deleted.epub")
        books.put("One.sdr/leftover.epub")

        assertEquals(emptyList<LibraryBook>(), refreshed())
    }

    @Test
    fun `reads an epub's title and cover, scaled down for a widget`() {
        books.put("one.epub", epub("The Title", cover = png(1200, 1800)))

        val book = refreshed().single()

        assertEquals("The Title", book.title)
        val cover = BitmapFactory.decodeFile(book.coverPath)
        assertEquals(240 to 360, cover.width to cover.height)
    }

    @Test
    fun `an epub with no cover, or an unreadable one, has none`() {
        books.put("plain.epub", epub("Plain"))
        books.put("broken.epub", "not a zip")

        val found = refreshed().associateBy { it.path.substringAfterLast('/') }

        assertEquals("Plain", found.getValue("plain.epub").title)
        assertNull(found.getValue("plain.epub").coverPath)
        assertNull(found.getValue("broken.epub").title)
        assertNull(found.getValue("broken.epub").coverPath)
    }

    @Test
    fun `says when each book's file was last modified, if the folder can tell`() {
        books.put("dated.epub", epub("Dated"), modified = 5_000)
        books.put("undated.epub", epub("Undated"), modified = 0)

        val found = refreshed().associateBy { it.title }

        assertEquals(Instant.ofEpochMilli(5_000), found.getValue("Dated").modified)
        assertNull(found.getValue("Undated").modified)
    }

    @Test
    fun `takes when each book was last opened from KOReader's history`() {
        books.put("opened.epub", epub("Opened"))
        books.put("new.epub", epub("New"))
        history("opened.epub" to 500, "gone.epub" to 400)

        val found = refreshed().associateBy { it.title }

        assertEquals(Instant.ofEpochSecond(500), found.getValue("Opened").lastOpened)
        assertNull(found.getValue("New").lastOpened)
        assertEquals(2, found.size)
    }

    @Test
    fun `reads each new book once and unchanged books not again`() {
        books.put("one.epub", epub("One", cover = png(100, 150)))
        refreshed()
        assertEquals(listOf("one.epub"), books.opened)

        history("one.epub" to 700)
        val book = refreshed().single()

        assertEquals(listOf("one.epub"), books.opened)
        assertEquals("One", book.title)
        assertEquals(Instant.ofEpochSecond(700), book.lastOpened)
    }

    @Test
    fun `re-reads a changed book`() {
        books.put("one.epub", epub("Old", cover = png(100, 150)), modified = 1_000)
        val oldCover = refreshed().single().coverPath!!

        books.put("one.epub", epub("New", cover = png(100, 150)), modified = 2_000)
        val book = refreshed().single()

        assertEquals("New", book.title)
        assertTrue(book.coverPath != oldCover)
        assertTrue(!File(oldCover).exists())
    }

    @Test
    fun `drops removed books and their covers`() {
        books.put("one.epub", epub("One", cover = png(100, 150)))
        val cover = File(refreshed().single().coverPath!!)

        books.remove("one.epub")

        assertEquals(emptyList<LibraryBook>(), refreshed())
        assertTrue(!cover.exists())
    }

    @Test
    fun `keeps the index across app restarts`() {
        books.put("one.epub", epub("One", cover = png(100, 150)))
        history("one.epub" to 500)
        val before = refreshed()

        val after = runBlocking { newRepository().books.first() }

        assertEquals(before, after)
        assertNotNull(after.single().coverPath)
    }

    @Test
    fun `tells a collector about a refresh`() = runBlocking {
        books.put("one.epub", epub("One"))
        val next = async(start = CoroutineStart.UNDISPATCHED) { repository.books.first { it.isNotEmpty() } }

        repository.refresh()

        assertEquals("One", next.await().single().title)
    }

    @Test
    fun `a folder that can't be listed keeps its books and doesn't hold the others back`() {
        books.put("sub/deeper/one.epub", epub("One"))
        books.put("gone.epub", epub("Gone"))
        refreshed()
        books.unlistable += "sub"
        books.remove("gone.epub")
        books.put("two.epub", epub("Two"))

        assertEquals(setOf("One", "Two"), titles(refreshed()))
    }

    @Test
    fun `the first scan finishes although one folder can never be listed`() {
        books.put("locked/hidden.epub", epub("Hidden"))
        books.put("one.epub", epub("One"))
        books.unlistable += "locked"

        assertEquals(setOf("One"), titles(refreshed()))
        assertTrue(status().scanned)
    }

    @Test
    fun `a Books folder that can't be listed leaves the index as it was`() {
        books.put("one.epub", epub("One"))
        val before = refreshed()
        books.unlistable += ""

        runBlocking {
            assertTrue(repository.refresh() is Try.Failure)
            assertEquals(before, repository.books.first())
        }
    }

    @Test
    fun `a book that can't be opened is listed and tried again next time`() {
        books.put("one.epub", epub("One"))
        books.unopenable += "one.epub"
        assertNull(refreshed().single().title)

        books.unopenable.clear()

        assertEquals("One", refreshed().single().title)
    }

    @Test
    fun `an unreadable history keeps the dates already known`() {
        books.put("one.epub", epub("One"))
        history("one.epub" to 500)
        refreshed()

        koreader.put("history.lua", "return {{{")

        assertEquals(Instant.ofEpochSecond(500), refreshed().single().lastOpened)
    }

    @Test
    fun `without KOReader access no book has been opened`() {
        books.put("one.epub", epub("One"))
        history("one.epub" to 500)
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.3, status = "complete", pages = 50))
        refreshed()
        folders.koreader = null

        val book = refreshed().single()

        assertNull(book.lastOpened)
        assertEquals(Triple(0f, false, null), Triple(book.progress, book.finished, book.pageCount))
    }

    @Test
    fun `takes progress, finished status and page count from each book's sidecar`() {
        books.put("reading.epub", epub("Reading"))
        books.put("reading.sdr/metadata.epub.lua", sidecar(percent = 0.42, status = "reading", pages = 751))
        books.put("done.pdf")
        koreader.put("docsettings$booksPath/done.sdr/metadata.pdf.lua", sidecar(percent = 0.9, status = "complete"))
        books.put("new.epub", epub("New"))

        val found = refreshed().associateBy { it.path.substringAfterLast('/') }

        val reading = found.getValue("reading.epub")
        assertEquals(Triple(0.42f, false, 751), Triple(reading.progress, reading.finished, reading.pageCount))
        val done = found.getValue("done.pdf")
        assertEquals(Triple(0.9f, true, null), Triple(done.progress, done.finished, done.pageCount))
        val new = found.getValue("new.epub")
        assertEquals(Triple(0f, false, null), Triple(new.progress, new.finished, new.pageCount))
    }

    @Test
    fun `follows a sidecar as KOReader rewrites it, and forgets one that is removed`() {
        books.put("one.epub", epub("One"))
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.1, pages = 100), modified = 1_000)
        assertEquals(0.1f, refreshed().single().progress)

        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.5, pages = 100), modified = 2_000)
        assertEquals(0.5f, refreshed().single().progress)

        books.remove("one.sdr/metadata.epub.lua")
        val book = refreshed().single()
        assertEquals(0f, book.progress)
        assertNull(book.pageCount)
    }

    @Test
    fun `reads an unchanged sidecar only once, also across app restarts`() {
        books.put("one.epub", epub("One"))
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.3))
        refreshed()
        books.opened.clear()

        runBlocking {
            val restarted = newRepository()
            restarted.refresh()
            assertEquals(0.3f, restarted.books.first().single().progress)
        }
        assertEquals(emptyList<String>(), books.opened)
    }

    @Test
    fun `an unreadable sidecar keeps the progress already known`() {
        books.put("one.epub", epub("One"))
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.3, pages = 50), modified = 1_000)
        refreshed()

        books.put("one.sdr/metadata.epub.lua", "return {{{", modified = 2_000)
        val book = refreshed().single()
        assertEquals(0.3f to 50, book.progress to book.pageCount)

        books.put("one.epub", epub("One, again"), modified = 3_000)
        assertEquals(0.3f, refreshed().single().progress)
    }

    @Test
    fun `an unreadable newest sidecar falls back to an older copy until it can be read`() {
        books.put("one.epub", epub("One"))
        koreader.put("docsettings$booksPath/one.sdr/metadata.epub.lua", sidecar(percent = 0.2), modified = 1_000)
        books.put("one.sdr/metadata.epub.lua", "return {{{", modified = 2_000)
        assertEquals(0.2f, refreshed().single().progress)

        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.8), modified = 2_000)

        assertEquals(0.8f, refreshed().single().progress)
    }

    @Test
    fun `without Books access the Library is empty`() {
        books.put("one.epub", epub("One"))
        refreshed()
        folders.books = null

        assertEquals(emptyList<LibraryBook>(), refreshed())
    }

    /** What a widget drawn now would find, as another process would after this one died. */
    private fun saved(): List<LibraryBook> = runBlocking { newRepository().books.first() }

    private fun titles(books: List<LibraryBook>) = books.map { it.title }.toSet()

    private fun numberedBooks(count: Int) = (1..count).map { "%02d.epub".format(it) }
        .onEach { books.put(it, epub(it.removeSuffix(".epub")), modified = 1_000L + it.take(2).toInt()) }

    @Test
    fun `reads recently opened books first, then the most recently added`() {
        books.put("a-old.epub", epub("Old"), modified = 1_000)
        books.put("b-new.epub", epub("New"), modified = 9_000)
        books.put("c-before.epub", epub("Before"))
        books.put("d-last.epub", epub("Last"))
        history("d-last.epub" to 900, "c-before.epub" to 800)

        refreshed()

        assertEquals(listOf("d-last.epub", "c-before.epub", "b-new.epub", "a-old.epub"), books.opened)
    }

    @Test
    fun `saves books while the first scan is still going`() {
        numberedBooks(40)
        val savedBefore = mutableMapOf<Int, Int>()
        books.onOpen = { savedBefore[books.opened.size] = saved().size }

        assertEquals(40, refreshed().size)

        // Nothing before the first book, then it at once, then more as the scan goes on.
        assertEquals(0, savedBefore[0])
        assertEquals(1, savedBefore[1])
        assertEquals(4, savedBefore[4])
        assertEquals(8, savedBefore[8])
        assertEquals(20, savedBefore[28])
    }

    @Test
    fun `a big first scan saves in steps that grow with what is already saved`() {
        numberedBooks(300)
        val saves = sortedSetOf(0)
        books.onOpen = { saves += saved().size }

        assertEquals(300, refreshed().size)
        saves += 300

        // Often enough that books keep appearing, but not a fixed step, which rewrites the index ever more.
        val steps = saves.zipWithNext()
        assertTrue(steps.all { (before, after) -> after - before <= maxOf(20, before / 4) })
        assertTrue(steps.last().let { (before, _) -> before > 200 })
        assertTrue("${saves.size} saves", saves.size <= 15)
    }

    @Test
    fun `a hashed sidecar's book is hashed once, also across app restarts`() {
        val book = epub("One")
        val hash = MessageDigest.getInstance("MD5")
            .apply {
                // KOReader's samples of a file this small: its first KiB, and 1 KiB at offset 1024 if any.
                update(book.copyOfRange(0, minOf(1024, book.size)))
                if (book.size > 1024) update(book.copyOfRange(1024, minOf(2048, book.size)))
            }
            .digest().joinToString("") { "%02x".format(it) }
        books.put("one.epub", book)
        koreader.put("hashdocsettings/${hash.take(2)}/$hash.sdr/metadata.epub.lua", sidecar(percent = 0.3))
        assertEquals(0.3f, refreshed().single().progress)
        books.opened.clear()

        runBlocking { newRepository().refresh() }

        assertEquals(emptyList<String>(), books.opened)

        // A changed file is hashed again.
        books.put("one.epub", book, modified = 2_000)
        books.opened.clear()
        runBlocking { newRepository().refreshReading() }
        runBlocking { newRepository().refresh() }

        assertTrue("one.epub" in books.opened)
    }

    @Test
    fun `a cancelled scan keeps what it read and the next one carries on`() {
        numberedBooks(12)
        runBlocking {
            lateinit var scan: Job
            books.onOpen = { if (books.opened.size == 10) scan.cancel() }
            scan = launch(start = CoroutineStart.LAZY) { repository.refresh() }
            scan.join()
        }
        assertEquals(11, saved().size)

        books.onOpen = {}
        books.opened.clear()

        assertEquals(12, refreshed().size)
        assertEquals(listOf("01.epub"), books.opened)
    }

    @Test
    fun `drops removed books before reading new ones`() {
        books.put("gone.epub", epub("Gone"))
        refreshed()
        books.remove("gone.epub")
        books.put("new.epub", epub("New"))
        var duringScan: Set<String?>? = null
        books.onOpen = { duringScan = titles(saved()) }

        refreshed()

        assertEquals(emptySet<String?>(), duringScan)
    }

    @Test
    fun `re-reading history alone updates when books were opened, without looking at the Books folder`() {
        books.put("one.epub", epub("One"))
        refreshed()
        history("one.epub" to 900)
        books.put("two.epub", epub("Two"))
        books.unlistable += ""

        runBlocking { assertTrue(repository.refreshReading() is Try.Success) }

        val book = saved().single()
        assertEquals(Instant.ofEpochSecond(900), book.lastOpened)
        assertEquals(listOf("one.epub"), books.opened)
    }

    @Test
    fun `history can be re-read during a scan, which keeps the newer dates`() {
        books.put("one.epub", epub("One"))
        history("one.epub" to 100)
        refreshed()
        books.put("two.epub", epub("Two"))
        books.onOpen = {
            history("one.epub" to 900)
            runBlocking { withTimeout(5_000) { repository.refreshReading() } }
            assertEquals(Instant.ofEpochSecond(900), saved().single().lastOpened)
        }

        val found = refreshed().associateBy { it.title }

        assertEquals(Instant.ofEpochSecond(900), found.getValue("One").lastOpened)
        assertEquals(2, found.size)
    }

    @Test
    fun `a return home re-reads the progress of recently opened books`() {
        books.put("one.epub", epub("One"))
        history("one.epub" to 500)
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.1), modified = 1_000)
        refreshed()
        books.put("one.sdr/metadata.epub.lua", sidecar(percent = 0.6, status = "complete"), modified = 2_000)

        runBlocking { assertTrue(repository.refreshReading() is Try.Success) }

        val book = saved().single()
        assertEquals(0.6f, book.progress)
        assertTrue(book.finished)
    }

    @Test
    fun `books found during a scan already have their progress`() {
        books.put("a.epub", epub("A"), modified = 2_000)
        books.put("b.epub", epub("B"), modified = 1_000)
        books.put("a.sdr/metadata.epub.lua", sidecar(percent = 0.4))
        var duringScan: Float? = null
        books.onOpen = { if (it == "b.epub") duringScan = saved().single().progress }

        refreshed()

        assertEquals(0.4f, duringScan)
    }

    private fun status(from: LibraryRepositoryImpl = repository) = runBlocking { from.status.first() }

    @Test
    fun `is scanned once a whole look at the Books folder has finished, also after a restart`() {
        assertEquals(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = false), status())

        refreshed()

        assertTrue(status().scanned)
        assertTrue(status(newRepository()).scanned)
    }

    @Test
    fun `is not scanned while the first scan is going, or after one that failed`() {
        books.put("One.epub", epub("One"))
        var during: Boolean? = null
        books.onOpen = { during = status().scanned }
        refreshed()
        assertEquals(false, during)

        val other = libraryRepository(folders, indexDirectory.newFolder())
        books.unlistable += ""
        runBlocking { other.refresh() }
        assertEquals(false, status(other).scanned)
    }

    @Test
    fun `tells a collector when access is taken away`() = runBlocking {
        books.put("One.epub", epub("One"))
        repository.refresh()
        val seen = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000) { repository.status.first { !it.booksAccess } }
        }

        folders.books = null
        repository.refresh()

        seen.await()
        assertEquals(LibraryStatus(booksAccess = false, koreaderAccess = true, scanned = false), status())
    }

    @Test
    fun `a Books folder that can't be read, such as on an SD card, is a scanned and empty Library`() {
        val granted = libraryRepository(
            FakeGrantedFolders(books = null, koreader = koreader),
            indexDirectory.root,
            access = accessTo(FakeGrantedFolders(books, koreader)),
        )
        runBlocking { granted.refresh() }

        assertEquals(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true), status(granted))
        assertEquals(emptyList<LibraryBook>(), runBlocking { granted.books.first() })
    }

    @Test
    fun `books KOReader opened outside the Books folder are left out`() {
        books.put("In.epub", epub("In"))
        koreader.put(
            "history.lua",
            """return { { time = 2, file = "/storage/1234-ABCD/Out.epub" }, { time = 1, file = "$booksPath/In.epub" } }""",
        )

        assertEquals(listOf("$booksPath/In.epub"), refreshed().map { it.path })
    }

    @Test
    fun `a sidecar folder that can't be listed for now keeps the progress already known`() {
        books.put("One.epub", epub("One"))
        books.put("One.sdr/metadata.epub.lua", sidecar(percent = 0.5, pages = 100))
        history("One.epub" to 10)
        refreshed()

        books.unlistable += "One.sdr"
        runBlocking { repository.refreshReading() }
        val during = refreshed().single()
        assertEquals(0.5f, during.progress)
        assertEquals(100, during.pageCount)

        books.unlistable.clear()
        books.put("One.sdr/metadata.epub.lua", sidecar(percent = 0.75), modified = 2_000)
        assertEquals(0.75f, refreshed().single().progress)
    }

    @Test
    fun `an older copy elsewhere doesn't replace progress from a folder that can't be listed`() {
        books.put("One.epub", epub("One"))
        books.put("One.sdr/metadata.epub.lua", sidecar(percent = 0.8), modified = 2_000)
        koreader.put("docsettings$booksPath/One.sdr/metadata.epub.lua", sidecar(percent = 0.2), modified = 1_000)
        refreshed()

        books.unlistable += "One.sdr"

        assertEquals(0.8f, refreshed().single().progress)
    }

    @Test
    fun `a place that never held anything and can't be listed doesn't hold progress back`() {
        books.put("One.epub", epub("One"))
        koreader.put("docsettings$booksPath/One.sdr/metadata.epub.lua", sidecar(percent = 0.2))
        books.put("One.sdr/other.txt")
        books.unlistable += "One.sdr"
        assertEquals(0.2f, refreshed().single().progress)

        koreader.put("docsettings$booksPath/One.sdr/metadata.epub.lua", sidecar(percent = 0.4), modified = 2_000)

        assertEquals(0.4f, refreshed().single().progress)
    }
}
