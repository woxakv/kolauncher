package io.github.woxakv.koreaderlauncher.domain.model

/** A dictionary folder that could not be used, and why. */
data class SkippedDictionary(val folderName: String, val reason: SkipReason)

/** Why a dictionary folder is left out. The UI layer words it. */
sealed interface SkipReason {
    data object FolderName : SkipReason
    data object NoIfoFile : SkipReason
    data object UnreadableIfoFile : SkipReason

    /** [type] is the sametypesequence of the .ifo file, or null when it has none. */
    data class UnsupportedType(val type: String?) : SkipReason
    data object LargeIndexOffsets : SkipReason
    data object NoIdxFile : SkipReason
    data object NoDictFile : SkipReason
}
