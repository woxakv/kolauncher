package io.github.woxakv.koreaderlauncher.data.local.dict

import android.content.Context
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val TAG = "StarDictDictionary"

/**
 * A StarDict dictionary KOReader has installed under `koreader/data/dict/`.
 *
 * [language] is the dictionary's *source* language, derived from the folder
 * name (see [StarDictDictionaryDataSource]); [bookName] is the human-readable
 * name the dictionary declares for itself in its `.ifo`, shown to the user
 * as the definition's attribution.
 */
data class InstalledDictionary(
    val folderName: String,
    val language: String,
    val bookName: String,
    val documentFile: DocumentFile,
)

/** What a scan of `koreader/data/dict/` found: the dictionaries that work, and the folders left out. */
data class DictionaryScan(val installed: List<InstalledDictionary>, val skipped: List<SkippedDictionary>)

// koreader/data/dict/ folders are named "<prefix>-<source>-<target>", e.g.
// "dict-en-en" (monolingual) or "wikdict-en-fr" (bilingual). Anything else is
// skipped rather than guessed at - a folder whose language can't be read off
// its name would otherwise mislabel every word it defines.
private val SUPPORTED_TYPE_SEQUENCES = setOf("h", "m", "g")

private val DICTIONARY_FOLDER_PATTERN = Regex("^(?:wikdict|dict)-([a-z]{2,3})-([a-z]{2,3})$")

/**
 * Discovers which StarDict dictionaries are actually installed, by scanning
 * the subfolders of the granted `koreader/data/dict/` tree. Nothing about the
 * set is hardcoded: a user's device may have any combination (a real Boox
 * Palma 2 had `dict-en-en`, `dict-es-es`, `dict-fr-fr`, `wikdict-en-fr` and
 * `wikdict-fr-en`), and each folder's `<basename>` varies too, so the `.ifo`
 * is found by extension rather than by an assumed file name.
 *
 * A dictionary this parser can't handle is skipped with a log line instead of
 * failing the scan - one odd dictionary must not take the user's other
 * working ones down with it.
 */
class StarDictDictionaryDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) {
    /**
     * @param dictRoot the granted `koreader/data/dict/` folder, resolved by
     * the caller (the repository layer owns SAF-grant resolution).
     */
    suspend fun listInstalledDictionaries(dictRoot: DocumentFile): List<InstalledDictionary> =
        scan(dictRoot).installed

    /** The same scan, with the folders it left out and the reason for each. */
    suspend fun scan(dictRoot: DocumentFile): DictionaryScan =
        withContext(dispatcherProvider.io) {
            val skipped = mutableListOf<SkippedDictionary>()
            val installed = dictRoot.listFiles()
                .filter { it.isDirectory }
                .mapNotNull { folder -> readDictionary(folder) { skipped += it } }
            DictionaryScan(installed, skipped)
        }

    private fun readDictionary(folder: DocumentFile, onSkipped: (SkippedDictionary) -> Unit): InstalledDictionary? {
        val folderName = folder.name ?: return null
        fun skip(reason: String): InstalledDictionary? {
            onSkipped(SkippedDictionary(folderName, reason))
            return null
        }
        val match = DICTIONARY_FOLDER_PATTERN.matchEntire(folderName.lowercase())
        if (match == null) {
            Log.i(TAG, "Skipping dictionary folder with unrecognized name: $folderName")
            return skip("the folder name is not dict-xx-xx or wikdict-xx-xx")
        }

        val ifoFile = folder.listFiles().firstOrNull {
            it.isFile && it.name?.endsWith(".ifo", ignoreCase = true) == true
        }
        if (ifoFile == null) {
            Log.w(TAG, "Skipping $folderName: no .ifo file")
            return skip("it has no .ifo file")
        }

        val ifo = runCatching { readIfo(ifoFile) }.getOrElse { error ->
            Log.w(TAG, "Skipping $folderName: could not read ${ifoFile.name}", error)
            return skip("its .ifo file could not be read")
        }

        // Only a single type for every entry (h HTML, m plain text, g Pango markup) is supported: with one
        // type there is no per-entry type prefix, so all three are read the same way and the tags of h and g
        // are stripped when a definition is shown. Mixed types would need per-entry parsing this doesn't do.
        val sameTypeSequence = ifo["sametypesequence"]
        if (sameTypeSequence !in SUPPORTED_TYPE_SEQUENCES) {
            Log.w(TAG, "Skipping $folderName: unsupported sametypesequence=$sameTypeSequence")
            return skip("its sametypesequence is ${sameTypeSequence ?: "missing"}, only h, m and g are supported")
        }

        // Absence means 32-bit (the spec's default), so only an explicit 64
        // is a reason to skip. Checked rather than ignored because 64-bit
        // offsets don't fail loudly - they'd parse into garbage offsets and
        // return nonsense definitions.
        if (ifo["idxoffsetbits"] == "64") {
            Log.w(TAG, "Skipping $folderName: 64-bit index offsets are not supported")
            return skip("it uses 64-bit index offsets, which are not supported")
        }

        // The definition reader needs both: an uncompressed .dict is not read.
        val names = folder.listFiles().mapNotNull { it.name?.lowercase() }
        if (names.none { it.endsWith(".idx") }) return skip("it has no .idx file")
        if (names.none { it.endsWith(".dict.dz") }) return skip("it has no .dict.dz file (an uncompressed .dict is not read)")

        return InstalledDictionary(
            folderName = folderName,
            language = match.groupValues[1],
            bookName = ifo["bookname"]?.takeIf { it.isNotBlank() } ?: folderName,
            documentFile = folder,
        )
    }

    /** `.ifo` is plain UTF-8 text: a magic first line, then `key=value` lines. */
    private fun readIfo(ifoFile: DocumentFile): Map<String, String> {
        val text = context.contentResolver.openInputStream(ifoFile.uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        }.orEmpty()

        return text.lineSequence()
            .mapNotNull { line ->
                val separator = line.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                line.substring(0, separator).trim() to line.substring(separator + 1).trim()
            }
            .toMap()
    }
}
