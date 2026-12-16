package io.github.woxakv.koreaderlauncher.domain.backup

import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardState

/* What a Backup reads and writes in ways the app itself never needs. */

fun interface AppOverridesRestore {
    /** Hides and renames exactly the apps in [overrides]. */
    suspend fun replaceAll(overrides: AppOverrides)
}

/** The dictionaries the user unselected, by folder name. */
interface DisabledDictionaries {
    suspend fun disabled(): Set<String>
    suspend fun setDisabled(folders: Set<String>)
}

/** The whole vocabulary review history. */
interface VocabReviewBackup {
    suspend fun allStates(): List<VocabCardState>

    /** Stores [states], each replacing the card of the same word and direction. All or none. */
    suspend fun save(states: List<VocabCardState>)
}
