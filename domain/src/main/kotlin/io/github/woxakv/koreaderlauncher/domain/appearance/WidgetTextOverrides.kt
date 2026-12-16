package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * Each Reading widget, with the Type roles it shows and the size in sp it draws each at when the
 * user has set none. A role drawn at several sizes is listed with its main one.
 */
enum class ReadingWidgetKind(val sizes: Map<TextRole, Int>) {
    CURRENTLY_READING(mapOf(TextRole.SECTION_HEADER to 16, TextRole.SUPPORTING to 14, TextRole.CAPTION to 12)),
    HIGHLIGHT_OF_THE_DAY(mapOf(TextRole.QUOTE to 14, TextRole.SUPPORTING to 12, TextRole.CAPTION to 12)),
    WORD_OF_THE_DAY(mapOf(TextRole.QUOTE to 18, TextRole.BODY to 13, TextRole.CAPTION to 12)),
    READING_STATS(mapOf(TextRole.SECTION_HEADER to 14, TextRole.CAPTION to 14)),
    BOOKSHELF(mapOf(TextRole.SECTION_HEADER to 12, TextRole.CAPTION to 12)),
    NEXT_IN_SERIES(mapOf(TextRole.CAPTION to 14)),
    ACTIVITY_HEATMAP(mapOf(TextRole.CAPTION to 14)),
    CURRENT_COVER(mapOf(TextRole.CAPTION to 14)),
}

/** What one widget's Advanced Appearance sets; a role it doesn't name follows the global look. */
data class WidgetTextOverrides(
    val fonts: Map<TextRole, FontRef> = emptyMap(),
    val sizes: Map<TextRole, Int> = emptyMap(),
) {
    /**
     * How much [kind]'s text of [role] is scaled: the size set over the built-in one, so a role
     * drawn at several sizes keeps its steps. 1 when none is set.
     */
    fun sizeFactor(kind: ReadingWidgetKind, role: TextRole): Float {
        val set = sizes[role] ?: return 1f
        val builtIn = kind.sizes[role] ?: return 1f
        return set.coerceIn(MIN_SP, MAX_SP) / builtIn.toFloat()
    }

    /** Null lets [role] follow the global font. */
    fun withFont(role: TextRole, font: FontRef?): WidgetTextOverrides =
        copy(fonts = if (font == null) fonts - role else fonts + (role to font))

    /** Null goes back to the built-in size. */
    fun withSize(role: TextRole, sp: Int?): WidgetTextOverrides =
        copy(sizes = if (sp == null) sizes - role else sizes + (role to sp.coerceIn(MIN_SP, MAX_SP)))

    fun stepped(kind: ReadingWidgetKind, role: TextRole, steps: Int): WidgetTextOverrides =
        withSize(role, (sizes[role] ?: kind.sizes.getValue(role)) + steps)

    companion object {
        const val MIN_SP = 8
        const val MAX_SP = 40
    }
}
