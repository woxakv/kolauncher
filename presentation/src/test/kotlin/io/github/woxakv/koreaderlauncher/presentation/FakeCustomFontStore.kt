package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import java.io.File

/** Fonts "stored" in memory: [nextImport] is the name of the next picked file, null for a bad one. */
class FakeCustomFontStore : CustomFontStore {
    var nextImport: String? = null
    val files = mutableMapOf<String, File>()

    override suspend fun import(uri: String, id: String): String? =
        nextImport?.also { files[id] = File("/app/files/fonts", id) }

    override suspend fun delete(id: String) {
        files -= id
    }

    override suspend fun file(id: String): File? = files[id]
}
