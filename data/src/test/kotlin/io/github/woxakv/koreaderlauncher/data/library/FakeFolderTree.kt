package io.github.woxakv.koreaderlauncher.data.library

import io.github.woxakv.koreaderlauncher.data.local.saf.FolderTree
import io.github.woxakv.koreaderlauncher.data.local.saf.GrantedFolders
import io.github.woxakv.koreaderlauncher.data.local.saf.ListedFile
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A granted folder held in memory. Paths given to it are relative to [rootPath]. */
class FakeFolderTree(override val rootPath: String) : FolderTree {

    private class Content(val bytes: ByteArray, val modified: Long)

    private val files = linkedMapOf<String, Content>()
    val opened = mutableListOf<String>()
    val unlistable = mutableSetOf<String>()
    val unopenable = mutableSetOf<String>()
    /** Runs before each file is opened, to look at or interfere with a scan under way. */
    var onOpen: (String) -> Unit = {}

    fun put(path: String, bytes: ByteArray = byteArrayOf(1), modified: Long = 1_000) {
        files["$rootPath/$path"] = Content(bytes, modified)
    }

    fun put(path: String, text: String, modified: Long = 1_000) = put(path, text.toByteArray(), modified)

    fun remove(path: String) {
        files.remove("$rootPath/$path")
    }

    fun uriOf(path: String) = "content://fake$rootPath/$path"

    private fun pathOf(file: ListedFile) = file.uri.removePrefix("content://fake")

    override fun list(directory: ListedFile?): List<ListedFile> {
        val parent = directory?.let(::pathOf) ?: rootPath
        if (parent.removePrefix(rootPath).removePrefix("/") in unlistable) throw IOException("Can't list $parent")
        return files.keys
            .filter { it.startsWith("$parent/") }
            .map { it.removePrefix("$parent/").substringBefore('/') }
            .distinct()
            .map { name ->
                val content = files["$parent/$name"]
                ListedFile(
                    name = name,
                    isDirectory = content == null,
                    size = content?.bytes?.size?.toLong() ?: 0,
                    lastModified = content?.modified ?: 0,
                    uri = "content://fake$parent/$name",
                )
            }
    }

    override fun open(file: ListedFile): InputStream? {
        val path = pathOf(file)
        val relative = path.removePrefix("$rootPath/")
        if (relative in unopenable) throw IOException("Can't open $path")
        onOpen(relative)
        opened += relative
        return files[path]?.bytes?.inputStream()
    }
}

class FakeGrantedFolders(
    var books: FakeFolderTree? = null,
    var koreader: FakeFolderTree? = null,
) : GrantedFolders {
    override suspend fun tree(target: StorageTarget): FolderTree? = when (target) {
        StorageTarget.BOOKS -> books
        StorageTarget.KOREADER -> koreader
    }
}

/** A synthetic epub, built in code so no real book is ever committed. */
fun epub(title: String?, cover: ByteArray? = null, metadata: String = ""): ByteArray {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        fun entry(name: String, bytes: ByteArray) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
        entry(
            "META-INF/container.xml",
            """<container><rootfiles><rootfile full-path="content.opf"/></rootfiles></container>""".toByteArray(),
        )
        val titleElement = title?.let { "<dc:title>$it</dc:title>" }.orEmpty()
        val coverItem = cover?.let { """<item id="c" href="cover.png" properties="cover-image"/>""" }.orEmpty()
        entry(
            "content.opf",
            (
                """<package xmlns:dc="http://purl.org/dc/elements/1.1/">""" +
                    "<metadata>$titleElement$metadata</metadata><manifest>$coverItem</manifest></package>"
                ).toByteArray(),
        )
        cover?.let { entry("cover.png", it) }
    }
    return out.toByteArray()
}

fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        entries.forEach { (name, bytes) ->
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
    }
    return out.toByteArray()
}

/** A synthetic Mobipocket file: a Palm database whose record 0 is the headers and record 1 the cover. */
fun mobi(title: String, authors: List<String>, cover: ByteArray): ByteArray {
    val exth = authors.map { 100 to it.toByteArray() } +
        (503 to title.toByteArray()) +
        (201 to ByteBuffer.allocate(4).putInt(0).array())
    val exthLength = 12 + exth.sumOf { 8 + it.second.size }
    val headerLength = 232
    val record0 = ByteBuffer.allocate(16 + headerLength + exthLength)
    record0.position(16)
    record0.put("MOBI".toByteArray()).putInt(headerLength)
    record0.putInt(28, 65001)
    record0.putInt(108, 1) // the first image record
    record0.putInt(128, 0x40) // has EXTH
    record0.position(16 + headerLength)
    record0.put("EXTH".toByteArray()).putInt(exthLength).putInt(exth.size)
    exth.forEach { (type, data) -> record0.putInt(type).putInt(8 + data.size).put(data) }

    val first = 78 + 2 * 8
    val database = ByteBuffer.allocate(first + record0.capacity() + cover.size)
    database.position(60)
    database.put("BOOKMOBI".toByteArray())
    database.putShort(76, 2)
    database.putInt(78, first)
    database.putInt(86, first + record0.capacity())
    database.position(first)
    database.put(record0.array()).put(cover)
    return database.array()
}
