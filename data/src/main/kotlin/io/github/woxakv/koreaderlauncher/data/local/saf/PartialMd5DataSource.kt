package io.github.woxakv.koreaderlauncher.data.local.saf

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private const val SAMPLE_SIZE = 1024

/** Where KOReader's `util.partialMD5` samples: the start, then 1 KiB * 4^i up to 1 GiB. */
private val SAMPLE_OFFSETS = listOf(0L) + (0..10).map { SAMPLE_SIZE.toLong() shl (2 * it) }

private const val HASHES_FILE = "partial_md5"

/** KOReader's identity for a book file: an MD5 of a few samples rather than the whole file. */
@Singleton
class PartialMd5DataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    // Reaching the far samples can mean reading the whole book, so each version is hashed once, also
    // across processes. Keyed on the URI; the value is "size|lastModified|hash".
    private val hashes by lazy { context.getSharedPreferences(HASHES_FILE, Context.MODE_PRIVATE) }

    fun hash(book: DocumentFile): String? =
        hash(book.uri.toString(), book.length(), book.lastModified()) {
            context.contentResolver.openInputStream(book.uri)
        }

    /** For a book a folder listing already described; [open] is only called for a version not yet hashed. */
    fun hash(uri: String, size: Long, lastModified: Long, open: () -> InputStream?): String? {
        val version = "$size|$lastModified|"
        val known = hashes.getString(uri, null)?.takeIf { it.startsWith(version) }
        return known?.removePrefix(version)
            ?: read(open)?.also { hashes.edit().putString(uri, version + it).apply() }
    }

    private fun read(open: () -> InputStream?): String? =
        open()?.use { stream ->
            val digest = MessageDigest.getInstance("MD5")
            val sample = ByteArray(SAMPLE_SIZE)
            var position = 0L
            for (offset in SAMPLE_OFFSETS) {
                if (!stream.skipFully(offset - position)) break
                val read = stream.readUpTo(sample)
                if (read == 0) break
                digest.update(sample, 0, read)
                position = offset + read
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }

    private fun InputStream.skipFully(count: Long): Boolean {
        var remaining = count
        while (remaining > 0) {
            val skipped = skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else if (read() >= 0) {
                remaining--
            } else {
                return false
            }
        }
        return true
    }

    private fun InputStream.readUpTo(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        return total
    }
}
