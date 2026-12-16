package io.github.woxakv.koreaderlauncher.domain.appearance

import java.io.File

/** The files of the Custom fonts in app storage, one per font id. */
interface CustomFontStore {
    /**
     * Copies the .ttf/.otf file at [uri] into app storage as the font [id]. Returns the file's
     * display name, or null if it isn't a font file or can't be read; nothing is replaced then.
     */
    suspend fun import(uri: String, id: String): String?

    /** Deletes the font's file, if any. */
    suspend fun delete(id: String)

    /** The font's file, or null when this device has none. */
    suspend fun file(id: String): File?

    companion object {
        /** The one font of earlier versions, kept in its old place. */
        const val LEGACY_ID = "legacy"
    }
}

/** The files of those of [fonts] that are on this device, by id. */
suspend fun CustomFontStore.filesOf(fonts: FontSettings): Map<String, File> =
    fonts.fonts.mapNotNull { font -> file(font.id)?.let { font.id to it } }.toMap()
