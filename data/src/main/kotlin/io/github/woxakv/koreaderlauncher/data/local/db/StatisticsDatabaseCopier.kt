package io.github.woxakv.koreaderlauncher.data.local.db

import android.content.Context
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "StatisticsDatabaseCopier"
private const val NO_SIDECAR = -1L

/**
 * SQLiteDatabase can't open a content:// SAF URI directly, so this copies
 * a KOReader database (statistics.sqlite3, vocabulary_builder.sqlite3) into
 * the app's private cache before it's queried.
 *
 * The copy is skipped when the source hasn't changed since the last one:
 * each SAF round trip is cheap on its own but not free in aggregate on a
 * slow e-ink device, and screens call this on every visit. "Unchanged" is
 * judged by a [SourceSignature] - the source's URI plus `lastModified()`/
 * `length()` of the main file *and* its `-wal`/`-shm` sidecars - recorded in
 * a `<cacheFileName>.meta` file next to the cached copy. The `-wal` sidecar
 * is the one that matters: KOReader writes in WAL mode, so a new write can
 * land there without touching the main file's own timestamp. The `.meta`
 * file alone is never trusted - if the cached copy itself is gone (the OS
 * may evict cacheDir files independently) a real copy happens regardless.
 * Pass `forceRefresh = true` to bypass the check entirely.
 *
 * `@Singleton` is required, not incidental: [withCachedDatabase] is called
 * concurrently by multiple widgets' independent Glance `SessionWorker`
 * compositions during a single [WidgetRefreshWorker] run, all writing to the
 * same fixed cache path. The [mutex] below only serializes those writers if
 * every caller shares one instance of this class - which Hilt only
 * guarantees when it's scoped to the `SingletonComponent`.
 *
 * The mutex protects the copy *and* the caller's read together, not just the
 * copy: callers open and query the returned file, and if a second caller's
 * copy overwrote the fixed cache path mid-read, the read could hit a
 * partially-overwritten file and throw a genuine `SQLiteException`. Routing
 * every caller through [withCachedDatabase] - the only way to obtain and use
 * a cache file - keeps the whole copy+read cycle under one lock.
 */
@Singleton
class StatisticsDatabaseCopier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) {
    private val mutex = Mutex()

    suspend fun <T> withCachedDatabase(
        documentFile: DocumentFile,
        cacheFileName: String = "statistics_cache.sqlite3",
        forceRefresh: Boolean = false,
        block: suspend (File) -> T,
    ): T = withContext(dispatcherProvider.io) {
        mutex.withLock {
            val file = refreshCacheLocked(documentFile, cacheFileName, forceRefresh)
            block(file)
        }
    }

    private fun refreshCacheLocked(
        documentFile: DocumentFile,
        cacheFileName: String,
        forceRefresh: Boolean,
    ): File {
        val outFile = File(context.cacheDir, cacheFileName)
        val metaFile = File(context.cacheDir, "$cacheFileName.meta")
        // Computed before the copy and recorded as-is afterwards: re-statting
        // after the copy could record a newer signature than the bytes copied.
        val signature = sourceSignature(documentFile)
        if (!forceRefresh && outFile.exists() && readSignature(metaFile) == signature) {
            return outFile
        }
        copyToCacheLocked(documentFile, cacheFileName)
        writeSignature(metaFile, signature)
        return outFile
    }

    private fun sourceSignature(documentFile: DocumentFile): String {
        val parent = documentFile.parentFile
        val wal = parent?.findFile("${documentFile.name}-wal")
        val shm = parent?.findFile("${documentFile.name}-shm")
        return listOf(
            documentFile.uri.toString(),
            documentFile.lastModified().toString(),
            documentFile.length().toString(),
            (wal?.lastModified() ?: NO_SIDECAR).toString(),
            (wal?.length() ?: NO_SIDECAR).toString(),
            (shm?.lastModified() ?: NO_SIDECAR).toString(),
            (shm?.length() ?: NO_SIDECAR).toString(),
        ).joinToString("\n")
    }

    private fun readSignature(metaFile: File): String? =
        try {
            if (metaFile.exists()) metaFile.readText() else null
        } catch (error: Exception) {
            Log.w(TAG, "Failed to read cache signature ${metaFile.path}", error)
            null
        }

    /**
     * Same temp-file-then-rename shape as the copy itself, so an interrupted
     * write never leaves a half-written signature that could match by
     * accident. A failure here only costs a redundant copy next time.
     */
    private fun writeSignature(metaFile: File, signature: String) {
        try {
            val tempFile = File.createTempFile("statistics_cache_meta", ".tmp", context.cacheDir)
            try {
                tempFile.writeText(signature)
                if (!tempFile.renameTo(metaFile)) {
                    tempFile.copyTo(metaFile, overwrite = true)
                }
            } finally {
                tempFile.delete()
            }
        } catch (error: Exception) {
            Log.w(TAG, "Failed to write cache signature ${metaFile.path}", error)
            metaFile.delete()
        }
    }

    private fun copyToCacheLocked(
        documentFile: DocumentFile,
        cacheFileName: String,
    ) {
        val outFile = File(context.cacheDir, cacheFileName)
        val input = context.contentResolver.openInputStream(documentFile.uri)
            ?: throw FileNotFoundException(documentFile.uri.toString())
        val tempFile = File.createTempFile("statistics_cache", ".tmp", context.cacheDir)
        input.use { inputStream ->
            tempFile.outputStream().use { output -> inputStream.copyTo(output) }
        }
        if (!tempFile.renameTo(outFile)) {
            tempFile.copyTo(outFile, overwrite = true)
            tempFile.delete()
        }

        copySidecarIfPresent(documentFile, "-wal", "$cacheFileName-wal")
        copySidecarIfPresent(documentFile, "-shm", "$cacheFileName-shm")
    }

    /**
     * Copies a WAL-mode sidecar file (`-wal`/`-shm`) alongside the main
     * cached database, if it exists on the source side. Sidecars are
     * optional - most of the time KOReader has already checkpointed and
     * there's nothing to copy, which is not an error. If a sidecar exists
     * but its copy fails for some other reason, that must not fail the
     * caller's main file copy, which already succeeded above.
     */
    private fun copySidecarIfPresent(
        documentFile: DocumentFile,
        suffix: String,
        cacheFileName: String,
    ) {
        val sidecar = documentFile.parentFile?.findFile("${documentFile.name}$suffix") ?: return
        try {
            val outFile = File(context.cacheDir, cacheFileName)
            val input = context.contentResolver.openInputStream(sidecar.uri)
                ?: throw FileNotFoundException(sidecar.uri.toString())
            val tempFile = File.createTempFile("statistics_cache_sidecar", ".tmp", context.cacheDir)
            input.use { inputStream ->
                tempFile.outputStream().use { output -> inputStream.copyTo(output) }
            }
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
        } catch (error: Exception) {
            Log.w(TAG, "Failed to copy sidecar file ${sidecar.uri}", error)
        }
    }
}
