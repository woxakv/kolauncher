package io.github.woxakv.koreaderlauncher.data.library

import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfOrder
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfView
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

private const val MODIFIED = 5_000_000L

/** Where a book's details come from, and which source wins. */
@RunWith(RobolectricTestRunner::class)
class LibraryMetadataTest {

    @get:Rule
    val indexDirectory = TemporaryFolder()

    @get:Rule
    val scratch = TemporaryFolder()

    private val booksPath = "/storage/emulated/0/Books"
    private val books = FakeFolderTree(booksPath)
    private val koreader = FakeFolderTree("/storage/emulated/0/koreader")
    private val folders = FakeGrantedFolders(books, koreader)
    private val pdfCovers = FakePdfCoverRenderer()

    private val repository by lazy { libraryRepository(folders, indexDirectory.root, pdfCovers) }

    private fun refreshed(): List<LibraryBook> = runBlocking {
        assertTrue(repository.refresh() is Try.Success)
        repository.books.first()
    }

    private fun refreshedBook(): LibraryBook = refreshed().single()

    /** A row of CoverBrowser's cache, matching a book of [size] bytes unless told otherwise. */
    private class Row(
        val file: String,
        val size: Long,
        val mtime: Long = MODIFIED / 1000,
        val inProgress: Int = 0,
        val ignoreMeta: String? = null,
        val pages: Int? = null,
        val title: String? = null,
        val authors: String? = null,
        val series: String? = null,
        val seriesIndex: Double? = null,
    )

    private var databases = 0

    private fun cache(vararg rows: Row, modified: Long = 1_000) {
        val file = scratch.newFile("cache${databases++}.sqlite3")
        file.delete()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE bookinfo (directory TEXT NOT NULL, filename TEXT NOT NULL, filesize INTEGER, " +
                    "filemtime INTEGER, in_progress INTEGER, ignore_meta TEXT, pages INTEGER, title TEXT, " +
                    "authors TEXT, series TEXT, series_index REAL, cover_bb_data BLOB)",
            )
            rows.forEach { row ->
                db.execSQL(
                    "INSERT INTO bookinfo VALUES (?,?,?,?,?,?,?,?,?,?,?,NULL)",
                    arrayOf<Any?>(
                        "$booksPath/", row.file, row.size, row.mtime, row.inProgress, row.ignoreMeta, row.pages,
                        row.title, row.authors, row.series, row.seriesIndex,
                    ),
                )
            }
        }
        koreader.put("settings/bookinfo_cache.sqlite3", file.readBytes(), modified)
    }

    /** Puts a book and returns its size. */
    private fun put(name: String, bytes: ByteArray = byteArrayOf(1, 2, 3)): Long {
        books.put(name, bytes, MODIFIED)
        return bytes.size.toLong()
    }

    private fun lua(table: String, props: String) = """return { ["$table"] = { $props } }"""

    private fun png(width: Int, height: Int): ByteArray = ByteArrayOutputStream().use { out ->
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out)
        out.toByteArray()
    }

    private fun coverSize(book: LibraryBook): Pair<Int, Int> =
        BitmapFactory.decodeFile(book.coverPath).let { it.width to it.height }

    private val fileMetadata = "<dc:creator>File Author</dc:creator>" +
        """<meta name="calibre:series" content="File Series"/>""" +
        """<meta name="calibre:series_index" content="1"/>"""

    // The file itself.

    @Test
    fun `reads an epub's authors, Calibre series and series number`() {
        books.put(
            "one.epub",
            epub(
                "One",
                metadata = "<dc:creator>Ann Author</dc:creator><dc:creator>Bo Writer</dc:creator>" +
                    """<meta name="calibre:series" content="The Cycle"/>""" +
                    """<meta name="calibre:series_index" content="2.5"/>""",
            ),
        )

        val book = refreshedBook()

        assertEquals(listOf("Ann Author", "Bo Writer"), book.authors)
        assertEquals("The Cycle", book.series)
        assertEquals(2.5, book.seriesNumber!!, 0.0)
    }

    @Test
    fun `reads an EPUB 3 series collection, passing over box sets`() {
        books.put(
            "one.epub",
            epub(
                "One",
                metadata = """<meta property="belongs-to-collection" id="box">Box</meta>""" +
                    """<meta refines="#box" property="collection-type">set</meta>""" +
                    """<meta property="belongs-to-collection" id="c">The Cycle</meta>""" +
                    """<meta refines="#c" property="collection-type">series</meta>""" +
                    """<meta refines="#c" property="group-position">3</meta>""",
            ),
        )

        val book = refreshedBook()

        assertEquals("The Cycle", book.series)
        assertEquals(3.0, book.seriesNumber!!, 0.0)
    }

    // CoverBrowser's cache.

    @Test
    fun `CoverBrowser's cache wins over the file`() {
        val size = put("one.epub", epub("File Title", metadata = fileMetadata))
        cache(
            Row(
                "one.epub", size, title = "Cached Title", authors = "Ann Author\nBo Writer",
                series = "Cached Series", seriesIndex = 4.0,
            ),
        )

        val book = refreshedBook()

        assertEquals("Cached Title", book.title)
        assertEquals(listOf("Ann Author", "Bo Writer"), book.authors)
        assertEquals("Cached Series", book.series)
        assertEquals(4.0, book.seriesNumber!!, 0.0)
    }

    @Test
    fun `what the cache lacks comes from the file`() {
        val size = put("one.epub", epub("File Title", metadata = fileMetadata))
        cache(Row("one.epub", size, title = "Cached Title"))

        val book = refreshedBook()

        assertEquals("Cached Title", book.title)
        assertEquals(listOf("File Author"), book.authors)
        assertEquals("File Series", book.series)
        assertEquals(1.0, book.seriesNumber!!, 0.0)
    }

    @Test
    fun `a series number is not borrowed from another series`() {
        val size = put("one.epub", epub("One", metadata = fileMetadata))
        cache(Row("one.epub", size, series = "Another Series"))

        val book = refreshedBook()

        assertEquals("Another Series", book.series)
        assertNull(book.seriesNumber)
    }

    @Test
    fun `stale, unfinished and ignored cache rows are not used`() {
        val sizes = listOf("size", "time", "unfinished", "ignored").associateWith { put("$it.pdf") }
        cache(
            Row("size.pdf", sizes.getValue("size") + 1, title = "No", pages = 9),
            Row("time.pdf", sizes.getValue("time"), mtime = 1, title = "No", pages = 9),
            Row("unfinished.pdf", sizes.getValue("unfinished"), inProgress = 1, title = "No", pages = 9),
            Row("ignored.pdf", sizes.getValue("ignored"), ignoreMeta = "Y", title = "No"),
        )

        val found = refreshed()

        assertEquals(4, found.size)
        found.forEach {
            assertNull(it.path, it.title)
            assertNull(it.path, it.pageCount)
        }
        assertEquals("size", found.single { it.path.endsWith("size.pdf") }.displayTitle)
    }

    @Test
    fun `takes page counts from the cache for fixed-layout books only`() {
        val names = listOf("a.pdf", "b.cbz", "c.cbr", "d.djvu", "e.epub", "f.mobi", "g.azw3", "h.fb2")
        cache(*names.map { Row(it, put(it), pages = 120) }.toTypedArray())

        val pages = refreshed().associate { it.path.substringAfterLast('/') to it.pageCount }

        assertEquals(names.associateWith { name -> 120.takeIf { name < "e" } }, pages)
    }

    @Test
    fun `the sidecar's page count wins, and the cache's stands in when it has none`() {
        val size = put("one.pdf")
        cache(Row("one.pdf", size, pages = 120))
        assertEquals(120, refreshedBook().pageCount)

        books.put("one.sdr/metadata.pdf.lua", "return { doc_pages = 130 }", modified = 1)
        assertEquals(130, refreshedBook().pageCount)

        books.put("one.sdr/metadata.pdf.lua", "return { percent_finished = 0.5 }", modified = 2)
        assertEquals(120, refreshedBook().pageCount)

        books.put("one.sdr/metadata.pdf.lua", "return { doc_pages = 130 }", modified = 3)
        refreshed()
        books.remove("one.sdr/metadata.pdf.lua")
        assertEquals(120, refreshedBook().pageCount)
    }

    @Test
    fun `a series number reaches the Bookshelf's series tag`() {
        books.put("one.epub", epub("One", metadata = fileMetadata))
        books.put("one.sdr/metadata.epub.lua", lua("doc_props", sidecarProps))

        val shelf = runBlocking {
            refreshed()
            GetBookshelfUseCase(repository)(BookshelfSettings(order = BookshelfOrder.LATEST_ADDED)).first()
        }

        assertEquals(7.0, (shelf as BookshelfView.Books).books.single().marks.seriesNumber!!, 0.0)
    }

    @Test
    fun `picks up a changed cache without reading the book again`() {
        val size = put("one.epub", epub("File Title"))
        cache(Row("one.epub", size, title = "First"))
        assertEquals("First", refreshedBook().title)

        cache(Row("one.epub", size, title = "Second"), modified = 2_000)

        assertEquals("Second", refreshedBook().title)
        assertEquals(1, books.opened.count { it == "one.epub" })
    }

    @Test
    fun `a cache that can't be read keeps what it already said`() {
        val size = put("one.epub", epub("File Title"))
        cache(Row("one.epub", size, title = "Cached"))
        refreshed()

        koreader.put("settings/bookinfo_cache.sqlite3", "not a database", modified = 3_000)

        assertEquals("Cached", refreshedBook().title)
    }

    @Test
    fun `without a cache row for it a removed cache is forgotten`() {
        val size = put("one.epub", epub("File Title"))
        cache(Row("one.epub", size, title = "Cached"))
        refreshed()

        koreader.remove("settings/bookinfo_cache.sqlite3")

        assertEquals("File Title", refreshedBook().title)
    }

    // Sidecars and custom metadata.

    private val sidecarProps = """["title"] = "Sidecar Title", ["authors"] = "Side Author", """ +
        """["series"] = "Side Series", ["series_index"] = 7"""

    @Test
    fun `the sidecar wins over the file and loses to the cache`() {
        val size = put("one.epub", epub("File Title", metadata = fileMetadata))
        books.put("one.sdr/metadata.epub.lua", lua("doc_props", sidecarProps))

        val fromSidecar = refreshedBook()
        assertEquals("Sidecar Title", fromSidecar.title)
        assertEquals(listOf("Side Author"), fromSidecar.authors)
        assertEquals("Side Series", fromSidecar.series)
        assertEquals(7.0, fromSidecar.seriesNumber!!, 0.0)

        cache(Row("one.epub", size, title = "Cached Title"))

        val withCache = refreshedBook()
        assertEquals("Cached Title", withCache.title)
        assertEquals(listOf("Side Author"), withCache.authors)
    }

    @Test
    fun `custom metadata wins over everything, field by field`() {
        val size = put("one.epub", epub("File Title", metadata = fileMetadata))
        cache(Row("one.epub", size, title = "Cached Title", authors = "Cached Author"))
        books.put("one.sdr/metadata.epub.lua", lua("doc_props", sidecarProps))
        books.put("one.sdr/custom_metadata.lua", lua("custom_props", """["title"] = "My Title""""))

        val book = refreshedBook()

        assertEquals("My Title", book.title)
        assertEquals(listOf("Cached Author"), book.authors)
        assertEquals("Side Series", book.series)
    }

    @Test
    fun `finds sidecars and custom metadata under docsettings and hashdocsettings`() {
        put("one.pdf")
        put("two.pdf", "another book".toByteArray())
        val hash = MessageDigest.getInstance("MD5").digest("another book".toByteArray())
            .joinToString("") { "%02x".format(it) }
        koreader.put(
            "docsettings$booksPath/one.sdr/custom_metadata.lua",
            lua("custom_props", """["title"] = "In docsettings""""),
        )
        koreader.put(
            "hashdocsettings/${hash.take(2)}/$hash.sdr/metadata.pdf.lua",
            lua("doc_props", """["title"] = "In hashdocsettings""""),
        )

        assertEquals(setOf("In docsettings", "In hashdocsettings"), refreshed().map { it.title }.toSet())
    }

    @Test
    fun `reads a sidecar again only when it changes`() {
        put("one.pdf")
        books.put("one.sdr/metadata.pdf.lua", lua("doc_props", """["title"] = "First""""), modified = 1)
        refreshed()
        assertEquals("First", refreshedBook().title)
        assertEquals(1, books.opened.count { it == "one.sdr/metadata.pdf.lua" })

        books.put("one.sdr/metadata.pdf.lua", lua("doc_props", """["title"] = "Second""""), modified = 2)

        assertEquals("Second", refreshedBook().title)
    }

    @Test
    fun `a half-written sidecar keeps what it said before and is read again`() {
        put("one.pdf")
        books.put("one.sdr/metadata.pdf.lua", lua("doc_props", """["title"] = "First""""), modified = 1)
        refreshed()

        books.put("one.sdr/metadata.pdf.lua", "return {{{", modified = 2)
        assertEquals("First", refreshedBook().title)

        books.put("one.sdr/metadata.pdf.lua", lua("doc_props", """["title"] = "Second""""), modified = 2)
        assertEquals("Second", refreshedBook().title)
    }

    @Test
    fun `without KOReader access the sidecar beside the book still counts`() {
        put("one.pdf")
        books.put("one.sdr/metadata.pdf.lua", lua("doc_props", """["title"] = "Beside""""))
        folders.koreader = null

        assertEquals("Beside", refreshedBook().title)
    }

    // Covers.

    @Test
    fun `a custom cover wins over the file's, and removing it brings the file's back`() {
        put("one.epub", epub("One", cover = png(100, 150)))
        books.put("one.sdr/cover.png", png(60, 90))

        assertEquals(60 to 90, coverSize(refreshedBook()))
        assertEquals(60 to 90, coverSize(refreshedBook()))

        books.remove("one.sdr/cover.png")

        assertEquals(100 to 150, coverSize(refreshedBook()))
    }

    @Test
    fun `a custom cover that can't be opened falls back to the file's and is tried again`() {
        put("one.epub", epub("One", cover = png(100, 150)))
        books.put("one.sdr/cover.png", png(60, 90))
        books.unopenable += "one.sdr/cover.png"
        assertEquals(100 to 150, coverSize(refreshedBook()))

        books.unopenable.clear()

        assertEquals(60 to 90, coverSize(refreshedBook()))
    }

    // Other formats.

    @Test
    fun `reads an fb2's title, authors, series and cover`() {
        val cover = java.util.Base64.getMimeEncoder().encodeToString(png(100, 150))
        put(
            "one.fb2",
            """<?xml version="1.0" encoding="windows-1251"?>
            <FictionBook xmlns:l="http://www.w3.org/1999/xlink"><description><title-info>
              <author><first-name>Анна</first-name><last-name>Автор</last-name></author>
              <author><nickname>bo</nickname></author>
              <book-title>Книга</book-title>
              <coverpage><image l:href="#c.png"/></coverpage>
              <sequence name="Цикл" number="2"/>
            </title-info></description>
            <binary id="c.png" content-type="image/png">$cover</binary></FictionBook>
            """.toByteArray(charset("windows-1251")),
        )

        val book = refreshedBook()

        assertEquals("Книга", book.title)
        assertEquals(listOf("Анна Автор", "bo"), book.authors)
        assertEquals("Цикл", book.series)
        assertEquals(2.0, book.seriesNumber!!, 0.0)
        assertEquals(100 to 150, coverSize(book))
    }

    @Test
    fun `reads a mobi's or azw3's title, authors and cover`() {
        listOf("one.mobi", "two.azw3").forEach { put(it, mobi("The Title", listOf("Ann", "Bo"), png(100, 150))) }

        val found = refreshed()

        assertEquals(2, found.size)
        found.forEach {
            assertEquals("The Title", it.title)
            assertEquals(listOf("Ann", "Bo"), it.authors)
            assertEquals(100 to 150, coverSize(it))
        }
    }

    @Test
    fun `reads a cbz's first page as its cover, and its ComicInfo`() {
        val info = "<ComicInfo><Title>Issue</Title><Series>Saga</Series><Number>3</Number>" +
            "<Writer>Ann, Bo</Writer></ComicInfo>"
        put(
            "one.cbz",
            zip(
                "__MACOSX/0.png" to png(10, 10),
                "p10.png" to png(40, 60),
                "p2.png" to png(100, 150),
                "ComicInfo.xml" to info.toByteArray(),
            ),
        )

        val book = refreshedBook()

        assertEquals("Issue", book.title)
        assertEquals(listOf("Ann", "Bo"), book.authors)
        assertEquals("Saga", book.series)
        assertEquals(3.0, book.seriesNumber!!, 0.0)
        assertEquals(100 to 150, coverSize(book))
    }

    @Test
    fun `a pdf's first page is its cover`() {
        put("one.pdf")
        pdfCovers.cover = png(100, 150)

        assertEquals(100 to 150, coverSize(refreshedBook()))
    }

    @Test
    fun `a book that tells nothing shows its filename and no cover`() {
        listOf("a.cbr", "b.djvu", "c.mobi", "d.fb2", "e.cbz", "f.pdf").forEach { put(it) }

        val found = refreshed()

        assertEquals(listOf("a", "b", "c", "d", "e", "f"), found.map { it.displayTitle }.sorted())
        found.forEach {
            assertNull(it.path, it.coverPath)
            assertEquals(it.path, emptyList<String>(), it.authors)
        }
        assertTrue(books.opened.none { it == "a.cbr" || it == "b.djvu" })
    }
}
