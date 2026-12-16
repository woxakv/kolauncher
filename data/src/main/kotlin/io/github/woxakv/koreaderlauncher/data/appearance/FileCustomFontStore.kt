package io.github.woxakv.koreaderlauncher.data.appearance

import android.content.ContentResolver
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The Custom fonts in app-private storage, one file per font id. A picked file is copied once, so the
 * font survives restarts without keeping a grant on the original.
 *
 * The copy goes to a temporary file first and is checked with [isLoadableFont] before it replaces the
 * font's file, so a bad pick never loses the current one.
 */
class FileCustomFontStore(
    private val contentResolver: ContentResolver,
    private val directory: File,
    private val isLoadableFont: (File) -> Boolean,
    private val ioDispatcher: CoroutineDispatcher,
) : CustomFontStore {

    private val fontsDirectory get() = File(directory, FONTS_DIRECTORY)

    /** The one font of earlier versions, still read where it was. */
    private val legacyFile get() = File(directory, LEGACY_FILENAME)

    override suspend fun import(uri: String, id: String): String? = withContext(ioDispatcher) {
        val source = Uri.parse(uri)
        val name = displayName(source)?.takeIf(::hasFontExtension) ?: return@withContext null
        val target = File(fontsDirectory, id)
        val pending = File(directory, "$id.pending")
        try {
            val copied = contentResolver.openInputStream(source)?.use { input ->
                pending.outputStream().use { output -> input.copyTo(output) }
            }
            if (copied == null || !isLoadableFont(pending)) {
                pending.delete()
                return@withContext null
            }
            fontsDirectory.mkdirs()
            if (!pending.renameTo(target)) {
                pending.copyTo(target, overwrite = true)
                pending.delete()
            }
            if (id == CustomFontStore.LEGACY_ID) legacyFile.delete()
            name
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't copy the picked font", e)
            pending.delete()
            null
        }
    }

    override suspend fun delete(id: String) {
        withContext(ioDispatcher) {
            File(fontsDirectory, id).delete()
            if (id == CustomFontStore.LEGACY_ID) legacyFile.delete()
        }
    }

    override suspend fun file(id: String): File? = withContext(ioDispatcher) {
        File(fontsDirectory, id).takeIf { it.exists() }
            ?: legacyFile.takeIf { id == CustomFontStore.LEGACY_ID && it.exists() }
    }

    private fun hasFontExtension(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".ttf") || lower.endsWith(".otf")
    }

    /** The picker's display name, or the URI's last segment for file:// URIs, which have none. */
    private fun displayName(uri: Uri): String? {
        val fromResolver = try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't read the picked file's name", e)
            null
        }
        return fromResolver ?: uri.lastPathSegment
    }

    companion object {
        private const val TAG = "FileCustomFontStore"
        private const val FONTS_DIRECTORY = "fonts"
        private const val LEGACY_FILENAME = "custom_font"

        /** True when the framework can build a Typeface from [file]. */
        fun isLoadableFont(file: File): Boolean = try {
            Typeface.createFromFile(file)
            true
        } catch (e: RuntimeException) {
            false
        }
    }
}
