package io.github.woxakv.koreaderlauncher.domain.appearance

/** The five type roles whose size the user can set (Design tokens). */
enum class TextRole(val label: String, val defaultSp: Int) {
    SCREEN_TITLE("Screen title", 28),
    SECTION_HEADER("Section header", 20),
    BODY("Body", 18),
    SUPPORTING("Supporting", 16),
    CAPTION("Caption", 14),
}

/**
 * The size in sp of each [TextRole], on top of the global Text size. Every size stays within
 * [MIN_SP] to [MAX_SP]: nothing readable is below 14sp.
 */
data class TextSizes(
    val screenTitle: Int = TextRole.SCREEN_TITLE.defaultSp,
    val sectionHeader: Int = TextRole.SECTION_HEADER.defaultSp,
    val body: Int = TextRole.BODY.defaultSp,
    val supporting: Int = TextRole.SUPPORTING.defaultSp,
    val caption: Int = TextRole.CAPTION.defaultSp,
) {
    operator fun get(role: TextRole): Int = when (role) {
        TextRole.SCREEN_TITLE -> screenTitle
        TextRole.SECTION_HEADER -> sectionHeader
        TextRole.BODY -> body
        TextRole.SUPPORTING -> supporting
        TextRole.CAPTION -> caption
    }

    /** These sizes with [role] set to [sp], clamped to the range. */
    fun with(role: TextRole, sp: Int): TextSizes {
        val size = sp.coerceIn(MIN_SP, MAX_SP)
        return when (role) {
            TextRole.SCREEN_TITLE -> copy(screenTitle = size)
            TextRole.SECTION_HEADER -> copy(sectionHeader = size)
            TextRole.BODY -> copy(body = size)
            TextRole.SUPPORTING -> copy(supporting = size)
            TextRole.CAPTION -> copy(caption = size)
        }
    }

    val isDefault: Boolean get() = this == TextSizes()

    companion object {
        const val MIN_SP = 14
        const val MAX_SP = 40
    }
}
