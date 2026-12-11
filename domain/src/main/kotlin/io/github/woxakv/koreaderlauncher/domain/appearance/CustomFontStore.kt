package io.github.woxakv.koreaderlauncher.domain.appearance

import java.io.File

/** The single custom font slot in app storage. */
interface CustomFontStore {
    /**
     * Copies the .ttf/.otf file at [uri] into app storage, replacing any earlier font. Returns
     * the file's display name, or null if it isn't a font file or can't be read (the earlier
     * font is then left in place unless the copy had already started).
     */
    suspend fun import(uri: String): String?

    /** Deletes the stored font, if any. */
    suspend fun clear()

    /** The stored font file, or null when none has been picked. */
    suspend fun storedFontFile(): File?
}
