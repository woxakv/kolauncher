package io.github.woxakv.koreaderlauncher.data.local.saf

import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import javax.inject.Inject

/**
 * Resolves an absolute KOReader-recorded device path (from the .lua files)
 * to a DocumentFile under the granted SAF tree. A single seam shared by both
 * book lookups and koreader-settings lookups, and the mock point for
 * CurrentBookRepositoryImpl's tests.
 */
class KoreaderFileResolver @Inject constructor() {

    fun resolve(root: DocumentFile, absolutePath: String): DocumentFile? {
        val treeRootDocumentId = DocumentsContract.getTreeDocumentId(root.uri)
        // The folder the user granted is KOReader's, whatever it is named or wherever it is.
        val path = PathSegmentResolver.rootPath(treeRootDocumentId)
            ?.let { PathSegmentResolver.relocatedToGrantedKoreader(absolutePath, it) } ?: absolutePath
        val segments = PathSegmentResolver.relativeSegments(path, treeRootDocumentId) ?: return null
        return DocumentTreeResolver.resolve(root, segments)
    }
}
