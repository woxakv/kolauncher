package io.github.woxakv.koreaderlauncher.data.local.saf

import androidx.documentfile.provider.DocumentFile
import java.io.InputStream
import javax.inject.Inject

/** How [SidecarLocator] looks files up. [F] is whatever the lookup hands back. */
interface SidecarFiles<F : Any> {
    /** False when the book's folder can't be read: no Books grant, or a book in private app storage. */
    val booksReadable: Boolean
    fun inBooks(path: String): F?
    fun inKoreader(path: String): F?
    fun lastModified(file: F): Long
    fun partialMd5(book: F): String?
}

/**
 * Finds a book's sidecar (`<name>.sdr/metadata.<ext>.lua`) wherever KOReader's "book metadata
 * location" setting put it: beside the book, under KOReader's own `docsettings` folder, or under
 * `hashdocsettings` by the book's partial MD5. Changing the setting leaves old copies behind, so the
 * most recently written one comes first, as in KOReader's `DocSettings:open`.
 */
class SidecarLocator @Inject constructor(
    private val fileResolver: KoreaderFileResolver,
    private val partialMd5: PartialMd5DataSource,
) {
    /**
     * Every reachable copy, newest first, so a caller can fall back past an unreadable one.
     *
     * [booksRoot] is null when the book's folder can't be read (no Books grant, or a book in
     * private app storage). Copies inside the KOReader folder are still found, except a hashed one:
     * that needs the book itself to hash, so it is also missed once the book is deleted.
     */
    fun locate(bookFilePath: String, koreaderRoot: DocumentFile, booksRoot: DocumentFile?): List<DocumentFile> =
        locate(bookFilePath, ResolvedFiles(koreaderRoot, booksRoot))

    /**
     * The same rules over any [files], such as the folder listings of a Library scan. [name] asks for
     * another file of the sidecar folder, such as `custom_metadata.lua`.
     */
    fun <F : Any> locate(bookFilePath: String, files: SidecarFiles<F>, name: String? = null): List<F> {
        val fileName = bookFilePath.substringAfterLast('/')
        // "_" for a file without an extension mirrors KOReader's `DocSettings.getSidecarFilename`.
        val sidecarName = name ?: "metadata.${fileName.substringAfterLast('.', "_")}.lua"
        val pathWithoutExtension = bookFilePath.dropLast(fileName.length) + fileName.substringBeforeLast('.')

        // In KOReader's order of preference: the stable sort keeps it among equally recent copies.
        return listOfNotNull(
            lookUp(files) { if (files.booksReadable) files.inBooks("$pathWithoutExtension.sdr/$sidecarName") else null },
            lookUp(files) { files.inKoreader("$DOC_SETTINGS_DIR$pathWithoutExtension.sdr/$sidecarName") },
            lookUp(files) { locateHashed(bookFilePath, sidecarName, files) },
        ).sortedByDescending { (_, lastModified) -> lastModified }
            .map { (sidecar, _) -> sidecar }
    }

    /** One location failing must not hide the copies in the others. */
    private fun <F : Any> lookUp(files: SidecarFiles<F>, location: () -> F?): Pair<F, Long>? =
        runCatching { location()?.let { it to files.lastModified(it) } }.getOrNull()

    private fun <F : Any> locateHashed(bookFilePath: String, sidecarName: String, files: SidecarFiles<F>): F? {
        // Hashing reads the book, so skip it unless KOReader has ever used this location.
        if (!files.booksReadable || files.inKoreader(HASH_DOC_SETTINGS_DIR) == null) return null
        val hash = files.inBooks(bookFilePath)?.let(files::partialMd5) ?: return null
        return files.inKoreader("$HASH_DOC_SETTINGS_DIR/${hash.take(2)}/$hash.sdr/$sidecarName")
    }

    /** Walks the granted trees one path segment at a time: fine for one book, too slow for a Library. */
    private inner class ResolvedFiles(
        private val koreaderRoot: DocumentFile,
        private val booksRoot: DocumentFile?,
    ) : SidecarFiles<DocumentFile> {
        override val booksReadable: Boolean get() = booksRoot != null
        override fun inBooks(path: String) = booksRoot?.let { fileResolver.resolve(it, path) }
        override fun inKoreader(path: String) = fileResolver.resolve(koreaderRoot, path)
        override fun lastModified(file: DocumentFile) = file.lastModified()
        override fun partialMd5(book: DocumentFile) = partialMd5.hash(book)
    }

    private companion object {
        const val DOC_SETTINGS_DIR = "$KOREADER_ROOT_PATH/docsettings"
        const val HASH_DOC_SETTINGS_DIR = "$KOREADER_ROOT_PATH/hashdocsettings"
    }
}

/** [SidecarFiles] over folder listings, so a whole Library lists each folder only once. */
class ListedSidecarFiles(
    private val books: FolderListing?,
    private val koreader: FolderListing?,
    private val partialMd5: PartialMd5DataSource,
) : SidecarFiles<ListedFile> {
    private val inKoreaderFolder = HashSet<ListedFile>()

    /**
     * How many lookups failed, as opposed to finding nothing: if this grew during a [SidecarLocator]
     * call, a copy may exist that the call couldn't see.
     */
    var failures = 0
        private set

    override val booksReadable: Boolean get() = books != null
    override fun inBooks(path: String) = countingFailure { books?.find(path) }
    override fun inKoreader(path: String) =
        countingFailure { koreader?.find(path) }?.also(inKoreaderFolder::add)
    override fun lastModified(file: ListedFile) = file.lastModified
    override fun partialMd5(book: ListedFile): String? = books?.let { folder ->
        countingFailure { partialMd5.hash(book.uri, book.size, book.lastModified) { folder.open(book) } }
            .also { if (it == null) failures++ }
    }

    private fun <T> countingFailure(lookUp: () -> T): T = try {
        lookUp()
    } catch (failure: Exception) {
        failures++
        throw failure
    }

    /** Opens a file these lookups found, through the folder it was found in. */
    fun open(file: ListedFile): InputStream? =
        if (file in inKoreaderFolder) koreader?.open(file) else books?.open(file)
}
