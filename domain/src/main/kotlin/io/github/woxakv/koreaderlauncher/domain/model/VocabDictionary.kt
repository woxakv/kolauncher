package io.github.woxakv.koreaderlauncher.domain.model

/** A dictionary KOReader has installed, and whether the Vocabulary tab and Word of the day look words up in it. */
data class VocabDictionary(
    val folderName: String,
    val name: String,
    val language: String,
    val enabled: Boolean,
)
