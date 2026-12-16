package io.github.woxakv.koreaderlauncher.domain.backup

/**
 * A Backup: the launcher's settings, hidden and renamed apps, vocabulary review progress and the
 * Pages with all their widgets, as one readable, versioned text file. It holds no font file or
 * background picture, and no folder access.
 */
interface BackupManager {
    /** The Backup file's text for the current settings. */
    suspend fun export(): String

    /**
     * Checks all of [text] first; only a valid Backup is applied. Any other result leaves everything
     * as it was. Hosted widgets cannot be bound from here: the result lists them for
     * [WidgetRestorer], and this device's are already gone by then.
     */
    suspend fun import(text: String): BackupImportResult

    /** Checks [text] without applying it: why it can't be imported, or null if it can. */
    suspend fun validate(text: String): BackupImportResult.Rejected?

    /** Whether importing [text] removes this device's Hosted widgets in favour of its own. */
    suspend fun replacesWidgets(text: String): Boolean
}

sealed interface BackupImportResult {
    /**
     * Applied. Folder access has to be granted again. [missingFonts] names the Backup's fonts that
     * have no file on this device; [chooseBackground] is set when it had a background picture and
     * this device has none. [widgets] are still to be put on the Pages.
     */
    data class Restored(
        val missingFonts: List<String> = emptyList(),
        val chooseBackground: Boolean = false,
        val widgets: List<BackupWidget> = emptyList(),
    ) : BackupImportResult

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
