package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * The type roles: the job a piece of text does. Each has a size the user can set (Design tokens)
 * and a font (see [FontSettings]). [QUOTE] is for highlighted passages and the word of the day.
 */
enum class TextRole(val defaultSp: Int) {
    SCREEN_TITLE(28),
    SECTION_HEADER(20),
    BODY(18),
    SUPPORTING(16),
    CAPTION(14),
    QUOTE(28),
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
    val quote: Int = TextRole.QUOTE.defaultSp,
) {
    operator fun get(role: TextRole): Int = when (role) {
        TextRole.SCREEN_TITLE -> screenTitle
        TextRole.SECTION_HEADER -> sectionHeader
        TextRole.BODY -> body
        TextRole.SUPPORTING -> supporting
        TextRole.CAPTION -> caption
        TextRole.QUOTE -> quote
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
            TextRole.QUOTE -> copy(quote = size)
        }
    }

    val isDefault: Boolean get() = this == TextSizes()

    companion object {
        const val MIN_SP = 14
        const val MAX_SP = 40
    }
}
