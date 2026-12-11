package io.github.woxakv.koreaderlauncher.data.local.saf

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.receive.BooksFolderAccess
import io.github.woxakv.koreaderlauncher.domain.receive.BooksFolderWriter
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import javax.inject.Inject

/** Writes into the Books folder the user granted, in its top folder only. */
class SafBooksFolderWriter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageAccess: StorageAccessLocalDataSource,
) : BooksFolderWriter {

    override suspend fun access(): BooksFolderAccess {
        val tree = storageAccess.grantedTreeUriString(StorageTarget.BOOKS) ?: return BooksFolderAccess.NONE
        val uri = Uri.parse(tree)
        val writable = context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
        return if (writable) BooksFolderAccess.WRITABLE else BooksFolderAccess.READ_ONLY
    }

    override suspend fun existingNames(): Set<String> = withContext(Dispatchers.IO) {
        root()?.listFiles()?.mapNotNull { it.name }?.toSet().orEmpty()
    }

    override suspend fun write(name: String, mimeType: String, input: InputStream): Boolean =
        withContext(Dispatchers.IO) {
            val root = root() ?: return@withContext false
            val file = root.createFile(mimeType, name) ?: return@withContext false
            val copied = runCatching {
                context.contentResolver.openOutputStream(file.uri)?.use { output -> input.copyTo(output) } != null
            }.getOrDefault(false)
            // No half-written book is left in the Library.
            if (!copied) runCatching { file.delete() }
            copied
        }

    private suspend fun root() = storageAccess.grantedTreeUriString(StorageTarget.BOOKS)
        ?.let(storageAccess::resolveGrantedRoot)
}
