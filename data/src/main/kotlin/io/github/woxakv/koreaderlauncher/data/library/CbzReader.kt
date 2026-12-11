package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.epub.EpubOpfLocator
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

private const val MAX_ENTRY_BYTES = 30L * 1024 * 1024
private val NUMBER_OR_TEXT = Regex("\\d+|\\D+")

/** A CBZ is a zip of page images, sometimes with a `ComicInfo.xml` describing them. */
internal fun readCbz(file: File): BookDetails = ZipFile(file).use { zip ->
    val entries = zip.entries().asSequence()
        .filterNot { entry -> entry.isDirectory || entry.size > MAX_ENTRY_BYTES }
        .filterNot { entry -> entry.name.split('/').any { it.startsWith('.') || it == "__MACOSX" } }
        .toList()
    fun bytes(entry: ZipEntry) = zip.getInputStream(entry).use { it.readBytes() }

    val info = entries.firstOrNull { it.name.equals("ComicInfo.xml", ignoreCase = true) }
        ?.let { entry -> runCatching { zip.getInputStream(entry).use { EpubOpfLocator.parseXml(it) } }.getOrNull() }
    fun field(tag: String): String? = info?.getElementsByTagName(tag)?.item(0)?.textContent?.trim()?.ifEmpty { null }

    val firstPage = entries
        .filter { it.name.substringAfterLast('.').lowercase() in IMAGE_EXTENSIONS }
        .minWithOrNull(compareBy(PAGE_ORDER) { it.name.lowercase() })
    val series = field("Series")

    BookDetails(
        title = field("Title"),
        coverBytes = firstPage?.let(::bytes),
        authors = field("Writer")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty(),
        series = series,
        seriesNumber = series?.let { field("Number")?.toDoubleOrNull() },
    )
}

/** Digits compare as numbers, so page 2 comes before page 10. */
private val PAGE_ORDER = Comparator<String> { left, right ->
    val leftParts = NUMBER_OR_TEXT.findAll(left).map { it.value }.toList()
    val rightParts = NUMBER_OR_TEXT.findAll(right).map { it.value }.toList()
    leftParts.zip(rightParts)
        .map { (a, b) ->
            val numbers = a.toBigIntegerOrNull()?.let { x -> b.toBigIntegerOrNull()?.let(x::compareTo) }
            numbers ?: a.compareTo(b)
        }
        .firstOrNull { it != 0 }
        ?: leftParts.size.compareTo(rightParts.size)
}
