package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.epub.EpubCoverExtractor
import io.github.woxakv.koreaderlauncher.domain.library.BookFormat
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject

/** What a book file says about itself. */
class BookDetails(
    val title: String? = null,
    val coverBytes: ByteArray? = null,
    val authors: List<String> = emptyList(),
    val series: String? = null,
    val seriesNumber: Double? = null,
)

/**
 * Reads the details inside a book file. CBR and DjVu files tell nothing, and a PDF only gives its
 * cover: for those, titles and authors are whatever KOReader knows.
 */
class BookDetailsReader @Inject constructor(private val pdfCovers: PdfCoverRenderer) {

    /**
     * Throws if the file can't be read, so it can be tried again later; a file that can be read but
     * not understood just has no details. [open] is called at most once.
     */
    fun read(fileName: String, open: () -> InputStream?): BookDetails {
        val parse: (File) -> BookDetails = when (BookFormat.of(fileName)) {
            BookFormat.EPUB -> ::epub
            BookFormat.FB2 -> ::readFb2
            BookFormat.MOBI, BookFormat.AZW3 -> ::readMobi
            BookFormat.CBZ -> ::readCbz
            BookFormat.PDF -> { pdf -> BookDetails(coverBytes = pdfCovers.render(pdf)) }
            BookFormat.CBR, BookFormat.DJVU, null -> return BookDetails()
        }
        // Parsed from a local copy: all but FB2 need random access, which a content:// stream doesn't give.
        val copy = File.createTempFile("library_book_", ".tmp")
        return try {
            val stream = open() ?: throw FileNotFoundException(fileName)
            stream.use { input -> copy.outputStream().use { input.copyTo(it) } }
            runCatching { parse(copy) }.getOrDefault(BookDetails())
        } finally {
            copy.delete()
        }
    }

    private fun epub(file: File): BookDetails = EpubCoverExtractor.extractDetails(file).let {
        BookDetails(it.title, it.coverBytes, it.authors, it.series, it.seriesNumber)
    }
}
