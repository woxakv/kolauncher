package io.github.woxakv.koreaderlauncher.domain.model

/** A dictionary folder that could not be used, and why, in words for the user. */
data class SkippedDictionary(val folderName: String, val reason: String)
