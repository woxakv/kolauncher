package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlinx.coroutines.flow.first

/** A file's name without its .ttf or .otf ending. */
fun fontNameOf(fileName: String): String = fileName.trim().replace(Regex("\\.(ttf|otf)$", RegexOption.IGNORE_CASE), "")

/** Adds a font file under its file name; a listed font of that name without a file takes it instead. */
class AddFontUseCase(
    private val settings: AppearanceSettingsRepository,
    private val store: CustomFontStore,
    private val newId: () -> String,
) {
    /** The id of the font, or null, changing nothing, when the file at [uri] isn't a usable font. */
    suspend operator fun invoke(uri: String): String? {
        val id = newId()
        val name = store.import(uri, id)?.let(::fontNameOf) ?: return null
        val waiting = settings.appearance.first().fonts.named(name)?.takeIf { store.file(it.id) == null }
        if (waiting != null) {
            store.delete(id)
            store.import(uri, waiting.id) ?: return null
            settings.updateFonts { it.attached(waiting.id) }
            return waiting.id
        }
        settings.updateFonts { it.added(id, name) }
        return id
    }
}

/** Gives a listed font its file again, after a Backup was restored on a device without it. */
class AttachFontFileUseCase(
    private val settings: AppearanceSettingsRepository,
    private val store: CustomFontStore,
) {
    suspend operator fun invoke(id: String, uri: String): Boolean {
        store.import(uri, id) ?: return false
        settings.updateFonts { it.attached(id) }
        return true
    }
}

class RenameFontUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(id: String, name: String) = settings.updateFonts { it.renamed(id, name) }
}

class DeleteFontUseCase(
    private val settings: AppearanceSettingsRepository,
    private val store: CustomFontStore,
) {
    suspend operator fun invoke(id: String) {
        settings.updateFonts { it.removed(id) }
        store.delete(id)
    }
}

class SetDefaultFontUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(font: FontRef) = settings.updateFonts { it.copy(default = font) }
}

class SetRoleFontUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(role: TextRole, font: FontRef?) = settings.updateFonts { it.withRole(role, font) }
}
