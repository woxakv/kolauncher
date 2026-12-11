package io.github.woxakv.koreaderlauncher.data.library

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer

private const val MAX_RECORD_BYTES = 20L * 1024 * 1024
private const val EXTH_AUTHOR = 100
private const val EXTH_COVER_OFFSET = 201
private const val EXTH_TITLE = 503

/**
 * MOBI and AZW3 are Palm databases. Record 0 holds the Mobipocket header and its EXTH list of
 * metadata; the cover is one of the later records. Neither carries a series.
 */
internal fun readMobi(file: File): BookDetails = RandomAccessFile(file, "r").use { database ->
    val header = ByteArray(78).also(database::readFully)
    if (String(header, 60, 8, Charsets.US_ASCII) != "BOOKMOBI") return BookDetails()
    val count = ByteBuffer.wrap(header).getShort(76).toInt() and 0xFFFF
    val offsets = LongArray(count) {
        val offset = database.readInt().toLong() and 0xFFFFFFFF
        database.skipBytes(4)
        offset
    }

    fun record(index: Int): ByteArray? {
        if (index !in offsets.indices) return null
        val end = if (index + 1 < offsets.size) offsets[index + 1] else database.length()
        val length = end - offsets[index]
        if (length !in 1..MAX_RECORD_BYTES) return null
        database.seek(offsets[index])
        return ByteArray(length.toInt()).also(database::readFully)
    }

    val first = record(0) ?: return BookDetails()
    val mobi = ByteBuffer.wrap(first)
    if (String(first, 16, 4, Charsets.US_ASCII) != "MOBI") return BookDetails()
    val headerLength = mobi.getInt(20)
    val charset = if (mobi.getInt(28) == 65001) Charsets.UTF_8 else charset("windows-1252")

    val exth = mutableListOf<Pair<Int, ByteArray>>()
    if (mobi.getInt(128) and 0x40 != 0) {
        mobi.position(16 + headerLength + 8) // past "EXTH" and its length
        repeat(mobi.getInt()) {
            val type = mobi.getInt()
            val data = ByteArray(mobi.getInt() - 8)
            mobi.get(data)
            exth += type to data
        }
    }
    fun texts(type: Int) =
        exth.filter { it.first == type }.mapNotNull { String(it.second, charset).trim().ifEmpty { null } }

    // The header's own name for the book, for files whose EXTH list has no title.
    val fullName = runCatching { String(first, mobi.getInt(84), mobi.getInt(88), charset).trim() }.getOrNull()
    val cover = exth.firstOrNull { it.first == EXTH_COVER_OFFSET }
        ?.let { record(mobi.getInt(108) + ByteBuffer.wrap(it.second).getInt()) }

    BookDetails(
        title = texts(EXTH_TITLE).firstOrNull() ?: fullName?.ifEmpty { null },
        coverBytes = cover,
        authors = texts(EXTH_AUTHOR),
    )
}
