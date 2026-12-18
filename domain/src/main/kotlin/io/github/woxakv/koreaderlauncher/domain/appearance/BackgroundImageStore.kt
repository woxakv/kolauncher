package io.github.woxakv.koreaderlauncher.domain.appearance

import java.io.File

/** The Background pictures kept in app storage. */
interface BackgroundImageStore {
    /**
     * Copies the picture at [uri] into app storage, beside the others. Returns the stored file's
     * name, new on every import, or null if it isn't a picture that can be read (nothing is
     * then added).
     */
    suspend fun import(uri: String): String?

    /** Deletes the stored picture called [name], if there is one. */
    suspend fun delete(name: String)

    /** Deletes every stored picture. */
    suspend fun clear()

    /** The stored picture called [name], or null if it is gone. */
    suspend fun file(name: String): File?
}
