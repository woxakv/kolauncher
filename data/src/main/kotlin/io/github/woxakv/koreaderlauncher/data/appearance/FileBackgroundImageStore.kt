package io.github.woxakv.koreaderlauncher.data.appearance

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundImageStore
import io.github.woxakv.koreaderlauncher.domain.page.ItemIdGenerator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The Background pictures in app-private storage, so they survive restarts without keeping a grant
 * on the originals. Each import gets a new file name, which is what tells the theme to reload.
 */
class FileBackgroundImageStore(
    private val contentResolver: ContentResolver,
    private val directory: File,
    private val isReadableImage: (File) -> Boolean,
    private val names: ItemIdGenerator,
    private val ioDispatcher: CoroutineDispatcher,
) : BackgroundImageStore {

    override suspend fun import(uri: String): String? = withContext(ioDispatcher) {
        val name = PREFIX + names.newId()
        val target = File(directory, name)
        try {
            val copied = contentResolver.openInputStream(Uri.parse(uri))?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            if (copied == null || !isReadableImage(target)) {
                target.delete()
                return@withContext null
            }
            name
        } catch (e: Exception) {
            Log.e("FileBackgroundImageStore", "Couldn't copy the picked picture", e)
            target.delete()
            null
        }
    }

    override suspend fun delete(name: String) {
        withContext(ioDispatcher) { storedFiles().filter { it.name == name }.forEach { it.delete() } }
    }

    override suspend fun clear() {
        withContext(ioDispatcher) { storedFiles().forEach { it.delete() } }
    }

    override suspend fun file(name: String): File? = withContext(ioDispatcher) {
        File(directory, name).takeIf { it.exists() }
    }

    private fun storedFiles(): List<File> =
        directory.listFiles { file -> file.name.startsWith(PREFIX) }.orEmpty().toList()

    companion object {
        private const val PREFIX = "background_"

        /** True when the framework can read a picture's size from [file]. */
        fun isReadableImage(file: File): Boolean {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            return bounds.outWidth > 0 && bounds.outHeight > 0
        }
    }
}
