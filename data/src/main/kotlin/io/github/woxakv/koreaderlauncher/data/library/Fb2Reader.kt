package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.epub.EpubOpfLocator
import io.github.woxakv.koreaderlauncher.data.local.epub.elements
import org.w3c.dom.Element
import java.io.File
import java.util.Base64

/** The whole document is held in memory, covers and illustrations included. */
private const val MAX_FB2_BYTES = 30L * 1024 * 1024

/** A FictionBook is one XML document: its `title-info` describes it, a `binary` holds the cover. */
internal fun readFb2(file: File): BookDetails {
    if (file.length() > MAX_FB2_BYTES) return BookDetails()
    val document = file.inputStream().use { EpubOpfLocator.parseXml(it) }
    val info = document.getElementsByTagName("title-info").item(0) as? Element ?: return BookDetails()

    val authors = info.descendants("author").mapNotNull { author ->
        listOf("first-name", "middle-name", "last-name").mapNotNull { author.text(it) }
            .joinToString(" ").ifEmpty { author.text("nickname") }
    }
    val sequence = info.descendants("sequence").firstOrNull()
    val series = sequence?.getAttribute("name")?.trim()?.ifEmpty { null }

    val coverId = info.descendants("coverpage").firstOrNull()?.descendants("image")?.firstOrNull()?.let(::href)
        ?.removePrefix("#")
    val cover = coverId?.let { id ->
        document.getElementsByTagName("binary").elements().firstOrNull { it.getAttribute("id") == id }
    }

    return BookDetails(
        title = info.text("book-title"),
        coverBytes = cover?.let { runCatching { Base64.getMimeDecoder().decode(it.textContent.trim()) }.getOrNull() },
        authors = authors,
        series = series,
        seriesNumber = series?.let { sequence.getAttribute("number").toDoubleOrNull() },
    )
}

private fun Element.descendants(tag: String): List<Element> = getElementsByTagName(tag).elements()

private fun Element.text(tag: String): String? =
    descendants(tag).firstOrNull()?.textContent?.trim()?.ifEmpty { null }

/** The link attribute, under whatever prefix the file gave the XLink namespace. */
private fun href(image: Element): String? {
    val attributes = image.attributes
    return (0 until attributes.length).map { attributes.item(it) }
        .firstOrNull { it.nodeName.substringAfter(':') == "href" }?.nodeValue
}
