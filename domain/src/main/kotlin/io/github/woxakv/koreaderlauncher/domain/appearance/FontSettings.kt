package io.github.woxakv.koreaderlauncher.domain.appearance

/** What a Type role or a widget points at: the system font or an added Custom font. */
sealed interface FontRef {
    data object System : FontRef

    data class Added(val id: String) : FontRef
}

/** A font the user added, under the name they gave it. Its file is kept by [CustomFontStore]. */
data class CustomFont(
    val id: String,
    val name: String,
    /** Counts the files given to a listed font, so that a new file is seen as a change. */
    val revision: Int = 0,
)

/**
 * The added fonts, the Default font and the roles given their own. A font can be listed without a
 * file on this device (after restoring a Backup); it is passed over until the file is added again.
 */
data class FontSettings(
    val fonts: List<CustomFont> = emptyList(),
    val default: FontRef = FontRef.System,
    /** Only the roles with their own font; every other follows [default]. */
    val roles: Map<TextRole, FontRef> = emptyMap(),
) {
    /**
     * The id of the font [role] is drawn in, or null for the system font: a widget's [override],
     * else the role's own font, else the Default. A font not in [available] is skipped.
     */
    fun resolve(role: TextRole, available: Set<String>, override: FontRef? = null): String? {
        val choice = listOfNotNull(override, roles[role], default).firstOrNull {
            it is FontRef.System || (it is FontRef.Added && it.id in available && fonts.any { font -> font.id == it.id })
        }
        return (choice as? FontRef.Added)?.id
    }

    /** The Default font's id, or null for the system font or a file not in [available]. */
    fun resolveDefault(available: Set<String>): String? =
        (default as? FontRef.Added)?.id?.takeIf { it in available }

    /** With a new font, its name made unlike the others'. */
    fun added(id: String, name: String): FontSettings = copy(fonts = fonts + CustomFont(id, freeName(name, id)))

    /** A blank name changes nothing. */
    fun renamed(id: String, name: String): FontSettings {
        if (name.isBlank()) return this
        val free = freeName(name, id)
        return copy(fonts = fonts.map { if (it.id == id) it.copy(name = free) else it })
    }

    /** Without the font; whatever used it follows the Default again. */
    fun removed(id: String): FontSettings {
        val gone = FontRef.Added(id)
        return FontSettings(
            fonts = fonts.filterNot { it.id == id },
            default = if (default == gone) FontRef.System else default,
            roles = roles.filterValues { it != gone },
        )
    }

    /** Null makes [role] follow the Default. */
    fun withRole(role: TextRole, font: FontRef?): FontSettings =
        copy(roles = if (font == null) roles - role else roles + (role to font))

    /** The font has been given a file again. */
    fun attached(id: String): FontSettings =
        copy(fonts = fonts.map { if (it.id == id) it.copy(revision = it.revision + 1) else it })

    fun named(name: String): CustomFont? = fonts.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    private fun freeName(name: String, id: String): String {
        val wanted = name.trim().ifBlank { "Font" }
        val taken = fonts.filterNot { it.id == id }.map { it.name.lowercase() }.toSet()
        if (wanted.lowercase() !in taken) return wanted
        return generateSequence(2) { it + 1 }.map { "$wanted $it" }.first { it.lowercase() !in taken }
    }
}
