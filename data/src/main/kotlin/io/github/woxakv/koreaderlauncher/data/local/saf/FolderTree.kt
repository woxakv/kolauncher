package io.github.woxakv.koreaderlauncher.data.local.saf

import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import java.io.InputStream

/** A file or folder as a listing of its parent describes it, so nothing about it needs asking again. */
data class ListedFile(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val uri: String,
)

/** A granted folder that is read a whole folder at a time. */
interface FolderTree {
    /** The folder's device path, as KOReader writes paths, without a trailing slash. */
    val rootPath: String

    /** Everything directly inside [directory], or inside the root when null. Throws if it can't be listed. */
    fun list(directory: ListedFile?): List<ListedFile>

    fun open(file: ListedFile): InputStream?
}

interface GrantedFolders {
    /** Null without a grant, or for a folder id that is not `<volume>:<folder>`. */
    suspend fun tree(target: StorageTarget): FolderTree?
}

/**
 * Finds files by device path in a [FolderTree], listing each folder at most once. It never sees later
 * changes, so make one per scan.
 */
class FolderListing(private val tree: FolderTree) {
    private val listings = HashMap<String, Map<String, ListedFile>>()

    val rootPath: String get() = tree.rootPath

    /** What is inside the folder at [path]; empty if there is no such folder under the root. */
    fun children(path: String): Collection<ListedFile> =
        childrenByName(PathSegmentResolver.relocatedToGrantedKoreader(path, rootPath)).values

    fun find(path: String): ListedFile? {
        val here = PathSegmentResolver.relocatedToGrantedKoreader(path, rootPath)
        return if (here.startsWith("$rootPath/")) {
            childrenByName(here.substringBeforeLast('/'))[here.substringAfterLast('/')]
        } else {
            null
        }
    }

    fun open(file: ListedFile): InputStream? = tree.open(file)

    private fun childrenByName(path: String): Map<String, ListedFile> = listings[path] ?: run {
        val children = if (path == rootPath) {
            tree.list(null)
        } else {
            find(path)?.takeIf { it.isDirectory }?.let(tree::list).orEmpty()
        }
        children.associateBy { it.name }.also { listings[path] = it }
    }
}
