package io.github.woxakv.koreaderlauncher.domain.backup

/**
 * A Backup: appearance and gesture settings plus the Pages with their Launcher widgets, as one
 * readable, versioned text file. Hosted widgets, folder access, the font file and the background
 * picture are tied to one install and are not in it; importing leaves the Hosted widgets on this
 * device as they are.
 */
interface BackupManager {
    /** The Backup file's text for the current settings. */
    suspend fun export(): String

    /**
     * Checks all of [text] first; only a valid Backup is applied, replacing appearance, gestures and
     * Pages. Any other result leaves every setting as it was.
     */
    suspend fun import(text: String): BackupImportResult

    /** Checks [text] without applying it: why it can't be imported, or null if it can. */
    suspend fun validate(text: String): BackupImportResult.Rejected?
}

sealed interface BackupImportResult {
    /**
     * Applied. Folder access has to be granted again, and the font chosen again
     * ([fontToChooseAgain] names the Backup's font, if it had one); the system font is used until then.
     * When a font file was already stored on this device it is kept ([fontKept]) and nothing needs choosing.
     */
    data class Restored(val fontToChooseAgain: String?, val fontKept: Boolean = false) : BackupImportResult

    /** A file that can't be imported: nothing was changed. */
    sealed interface Rejected : BackupImportResult

    /** Not a KoLauncher Backup at all. */
    data object NotABackup : Rejected

    /** Written by a newer KoLauncher ([version]) than this one reads. */
    data class TooNew(val version: Int) : Rejected

    /** A valid Backup that could not be saved; every setting was put back as it was. */
    data object WriteFailed : Rejected

    /** A KoLauncher Backup that is damaged or incomplete. */
    data object Damaged : Rejected
}
