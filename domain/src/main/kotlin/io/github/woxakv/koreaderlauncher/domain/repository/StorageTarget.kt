package io.github.woxakv.koreaderlauncher.domain.repository

/**
 * KOReader's settings/stats folder and the book library folder are commonly
 * sibling folders directly under the storage root, and Android's Storage
 * Access Framework refuses to grant the literal root itself - so the two
 * need independent grants rather than one covering both.
 */
enum class StorageTarget {
    /** Required: settings.reader.lua, history.lua, settings/statistics.sqlite3. */
    KOREADER,

    /** Optional: only needed to extract cover art from the book's epub. */
    BOOKS,
}

/** What a Reading widget says when it can't read KOReader's folder. */
const val ALLOW_KOREADER_ACCESS = "Allow access to your KOReader folder"

/** Whether Reading widgets show anything of this folder, and so must look again when its grant changes. */
val StorageTarget.feedsReadingWidgets: Boolean
    get() = this == StorageTarget.KOREADER || this == StorageTarget.BOOKS
