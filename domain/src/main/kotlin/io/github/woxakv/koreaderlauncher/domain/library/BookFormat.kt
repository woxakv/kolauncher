package io.github.woxakv.koreaderlauncher.domain.library

/** The kinds of file that count as a book of the Library. */
enum class BookFormat(
    val extension: String,
    /** One KOReader's manifest accepts. */
    val mimeType: String,
    /** Its pages are part of the document, rather than laid out when read. */
    val fixedLayout: Boolean = false,
) {
    EPUB("epub", "application/epub+zip"),
    PDF("pdf", "application/pdf", fixedLayout = true),
    MOBI("mobi", "application/x-mobipocket-ebook"),
    AZW3("azw3", "application/vnd.amazon.mobi8-ebook"),
    FB2("fb2", "application/x-fictionbook+xml"),
    CBZ("cbz", "application/vnd.comicbook+zip", fixedLayout = true),
    CBR("cbr", "application/vnd.comicbook-rar", fixedLayout = true),
    DJVU("djvu", "image/vnd.djvu", fixedLayout = true),
    ;

    companion object {
        /** The format a file's name or path says it is, by extension; null if it is no book. */
        fun of(path: String): BookFormat? {
            val extension = path.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == extension }
        }
    }
}
