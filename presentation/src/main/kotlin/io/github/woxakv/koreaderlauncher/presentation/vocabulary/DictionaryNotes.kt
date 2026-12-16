package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.domain.model.SkipReason
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import io.github.woxakv.koreaderlauncher.presentation.R

/** One line per folder left out, or null when there are none. */
internal fun skippedDictionariesNote(resources: Resources, skipped: List<SkippedDictionary>): String? =
    skipped.takeIf { it.isNotEmpty() }
        ?.joinToString("\n", prefix = resources.getString(R.string.dictionaries_not_used) + "\n") {
            resources.getString(R.string.dictionary_skipped, it.folderName, it.reason.text(resources))
        }

/** The text shown where there is no definition: the plain wording, and what was left out if anything. */
internal fun noDefinitionText(resources: Resources, skipped: List<SkippedDictionary>): String {
    val plain = resources.getString(R.string.no_definition)
    return skippedDictionariesNote(resources, skipped)?.let { "$plain\n\n$it" } ?: plain
}

private fun SkipReason.text(resources: Resources): String = when (this) {
    SkipReason.FolderName -> resources.getString(R.string.skip_folder_name)
    SkipReason.NoIfoFile -> resources.getString(R.string.skip_no_ifo)
    SkipReason.UnreadableIfoFile -> resources.getString(R.string.skip_unreadable_ifo)
    is SkipReason.UnsupportedType -> resources.getString(
        R.string.skip_unsupported_type,
        type ?: resources.getString(R.string.skip_type_missing),
    )
    SkipReason.LargeIndexOffsets -> resources.getString(R.string.skip_large_offsets)
    SkipReason.NoIdxFile -> resources.getString(R.string.skip_no_idx)
    SkipReason.NoDictFile -> resources.getString(R.string.skip_no_dict)
}
