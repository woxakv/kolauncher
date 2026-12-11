package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.saf.FolderListing
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedSidecarFiles
import io.github.woxakv.koreaderlauncher.data.local.saf.PartialMd5DataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.SidecarLocator
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.MessageDigest

/** The sidecar rules, applied to the batched folder listings a Library scan already holds. */
class ListedSidecarFilesTest {

    private val books = FakeFolderTree("/storage/emulated/0/Books")
    private val koreader = FakeFolderTree("/storage/emulated/0/koreader")
    private val partialMd5 = PartialMd5DataSource(mockk(relaxed = true))
    private val locator = SidecarLocator(KoreaderFileResolver(), partialMd5)

    private fun locate(withBooks: Boolean = true): List<String> {
        val files = ListedSidecarFiles(
            books = FolderListing(books).takeIf { withBooks },
            koreader = FolderListing(koreader),
            partialMd5 = partialMd5,
        )
        return locator.locate("/storage/emulated/0/Books/Foo.epub", files).map { it.uri }
    }

    @Test
    fun `finds the copies in all three locations, newest first`() {
        val book = "a short book".toByteArray()
        val hash = MessageDigest.getInstance("MD5").digest(book).joinToString("") { "%02x".format(it) }
        val hashed = "hashdocsettings/${hash.take(2)}/$hash.sdr/metadata.epub.lua"
        val inDocSettings = "docsettings/storage/emulated/0/Books/Foo.sdr/metadata.epub.lua"
        books.put("Foo.epub", book)
        books.put("Foo.sdr/metadata.epub.lua", modified = 20)
        koreader.put(inDocSettings, modified = 10)
        koreader.put(hashed, modified = 30)

        assertEquals(
            listOf(koreader.uriOf(hashed), books.uriOf("Foo.sdr/metadata.epub.lua"), koreader.uriOf(inDocSettings)),
            locate(),
        )
        assertEquals(listOf(koreader.uriOf(inDocSettings)), locate(withBooks = false))
    }
}
