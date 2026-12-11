package io.github.woxakv.koreaderlauncher.domain.appearance

import java.io.File

/** The single background image slot in app storage. */
interface BackgroundImageStore {
    /**
     * Copies the picture at [uri] into app storage, replacing any earlier one. Returns the stored
     * file's name, new on every import, or null if it isn't a picture that can be read (the
     * earlier one is then kept).
     */
    suspend fun import(uri: String): String?

    /** Deletes the stored picture, if any. */
    suspend fun clear()

    /** The stored picture called [name], or null if it is gone. */
    suspend fun file(name: String): File?
}
