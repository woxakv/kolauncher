package io.github.woxakv.koreaderlauncher.app

import org.junit.Assert.assertEquals
import org.junit.Test

class OpenBookMimeTypeTest {

    /** Each one is a type KOReader's manifest accepts. */
    @Test
    fun `every Library format is labelled with its own type`() {
        val expected = mapOf(
            "epub" to "application/epub+zip",
            "pdf" to "application/pdf",
            "mobi" to "application/x-mobipocket-ebook",
            "azw3" to "application/vnd.amazon.mobi8-ebook",
            "fb2" to "application/x-fictionbook+xml",
            "cbz" to "application/vnd.comicbook+zip",
            "cbr" to "application/vnd.comicbook-rar",
            "djvu" to "image/vnd.djvu",
        )

        assertEquals(expected, expected.keys.associateWith { OpenBookActivity.mimeTypeFor("/books/A.B.${it.uppercase()}") })
    }
}
