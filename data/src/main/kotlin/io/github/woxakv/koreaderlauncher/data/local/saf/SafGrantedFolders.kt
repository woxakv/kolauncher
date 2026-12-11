package io.github.woxakv.koreaderlauncher.data.local.saf

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/** [FolderTree] over the Storage Access Framework: one `ContentResolver` query per folder. */
class SafGrantedFolders @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageAccess: StorageAccessLocalDataSource,
) : GrantedFolders {

    override suspend fun tree(target: StorageTarget): FolderTree? {
        val treeUri = Uri.parse(storageAccess.grantedTreeUriString(target) ?: return null)
        val rootPath = PathSegmentResolver.rootPath(DocumentsContract.getTreeDocumentId(treeUri)) ?: return null
        return SafFolderTree(treeUri, rootPath)
    }

    private inner class SafFolderTree(private val treeUri: Uri, override val rootPath: String) : FolderTree {

        override fun list(directory: ListedFile?): List<ListedFile> {
            val directoryId = directory?.let { DocumentsContract.getDocumentId(Uri.parse(it.uri)) }
                ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, directoryId)
            val cursor = context.contentResolver.query(childrenUri, COLUMNS, null, null, null)
                ?: throw IOException("Can't list $childrenUri")
            return cursor.use {
                buildList {
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(1) ?: continue
                        add(
                            ListedFile(
                                name = name,
                                isDirectory = cursor.getString(2) == Document.MIME_TYPE_DIR,
                                size = cursor.getLong(3),
                                lastModified = cursor.getLong(4),
                                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0)).toString(),
                            ),
                        )
                    }
                }
            }
        }

        override fun open(file: ListedFile): InputStream? = context.contentResolver.openInputStream(Uri.parse(file.uri))
    }

    private companion object {
        /** Read by position in [list]. */
        val COLUMNS = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE,
            Document.COLUMN_LAST_MODIFIED,
        )
    }
}
