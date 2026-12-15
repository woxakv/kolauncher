package io.github.woxakv.koreaderlauncher.data.local.saf

/**
 * Pure path math: turns an absolute device path (as recorded by KOReader's
 * own .lua files) into the segments needed to walk down from a granted SAF
 * tree root via DocumentFile.findFile. No Android imports, so this is
 * testable on plain JVM.
 *
 * A granted tree's document id is `<volume>:<folder>`: the volume is `primary` for internal storage
 * (`/storage/emulated/0`) or the card's id, such as `ABCD-1234`, for a card or other volume. A card is
 * spelled `/storage/<volume>` in paths, or `/mnt/media_rw/<volume>` by some devices.
 */
object PathSegmentResolver {

    private const val PRIMARY_VOLUME = "primary"
    private const val PRIMARY_STORAGE_ROOT = "/storage/emulated/0/"

    /** The device path of a granted tree's folder, or null when its id is not `<volume>:<folder>`. */
    fun rootPath(treeRootDocumentId: String): String? {
        val volume = volumeOf(treeRootDocumentId) ?: return null
        val folder = treeRootDocumentId.substringAfter(':')
        return (volumeRoots(volume, PRIMARY_STORAGE_ROOT).first() + folder).trimEnd('/')
    }

    /**
     * [path] with KOReader's usual folder replaced by [treeRootPath], the folder the user granted as
     * KOReader's. The grant can be named otherwise (`KOReader`) or sit on an SD card, and files are still
     * found in it. Unchanged for a path elsewhere, and for a grant that is the usual folder or holds it
     * (the whole volume).
     */
    fun relocatedToGrantedKoreader(path: String, treeRootPath: String): String {
        if (path != KOREADER_ROOT_PATH && !path.startsWith("$KOREADER_ROOT_PATH/")) return path
        if (treeRootPath == KOREADER_ROOT_PATH || KOREADER_ROOT_PATH.startsWith("$treeRootPath/")) return path
        return treeRootPath + path.removePrefix(KOREADER_ROOT_PATH)
    }

    fun relativeSegments(
        absolutePath: String,
        treeRootDocumentId: String,
        primaryStorageRoot: String = PRIMARY_STORAGE_ROOT,
    ): List<String>? {
        val volume = volumeOf(treeRootDocumentId) ?: return null
        val storageRoot = volumeRoots(volume, primaryStorageRoot).firstOrNull { absolutePath.startsWith(it) }
            ?: return null

        val relativeToRoot = absolutePath.removePrefix(storageRoot)
        val treeRelativePrefix = treeRootDocumentId.substringAfter(':')

        val relativeToTree = if (treeRelativePrefix.isEmpty()) {
            relativeToRoot
        } else {
            val prefixWithSlash = "$treeRelativePrefix/"
            if (!relativeToRoot.startsWith(prefixWithSlash)) return null
            relativeToRoot.removePrefix(prefixWithSlash)
        }

        val segments = relativeToTree.split("/").filter { it.isNotEmpty() }
        return segments.ifEmpty { null }
    }

    private fun volumeOf(treeRootDocumentId: String): String? =
        treeRootDocumentId.substringBefore(':', missingDelimiterValue = "").takeIf { it.isNotEmpty() }

    /** The ways a path can start for [volume], each ending in a slash, the one to build paths with first. */
    private fun volumeRoots(volume: String, primaryStorageRoot: String): List<String> =
        if (volume == PRIMARY_VOLUME) {
            listOf(primaryStorageRoot)
        } else {
            listOf("/storage/$volume/", "/mnt/media_rw/$volume/")
        }
}
