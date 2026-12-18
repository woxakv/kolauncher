package io.github.woxakv.koreaderlauncher.domain.page

/**
 * The global spacing of a Page, in dp: **External spacing** between a widget's content and the edge of its
 * box (left and right, and above and below) and **Gap spacing** between the items inside a widget. The
 * vertical External can differ from the horizontal one only on an install that had Side margins
 * before External spacing existed: it keeps 0 above and below until External is first changed.
 */
data class PageSpacing(
    val externalHorizontalDp: Int = DEFAULT_EXTERNAL_DP,
    val externalVerticalDp: Int = DEFAULT_EXTERNAL_DP,
    val gapDp: Int = DEFAULT_GAP_DP,
) {
    /** Sets External spacing on all four sides, kept within [MIN_DP]..[MAX_DP]. */
    fun withExternal(dp: Int): PageSpacing = copy(externalHorizontalDp = coerce(dp), externalVerticalDp = coerce(dp))

    fun withGap(dp: Int): PageSpacing = copy(gapDp = coerce(dp))

    companion object {
        const val DEFAULT_EXTERNAL_DP = 16
        const val DEFAULT_GAP_DP = 0
        const val MIN_DP = 0
        const val MAX_DP = 48
        const val STEP_DP = 4

        fun coerce(dp: Int): Int = dp.coerceIn(MIN_DP, MAX_DP)
    }
}

/**
 * The spacing a widget draws with: its own values where it sets them, the global ones otherwise. A widget's
 * box is always exactly its grid cells; the spacing only moves what is drawn inside it.
 */
fun PageSpacing.resolvedFor(own: WidgetSpacing): PageSpacing = PageSpacing(
    externalHorizontalDp = own.externalDp ?: externalHorizontalDp,
    externalVerticalDp = own.externalDp ?: externalVerticalDp,
    gapDp = own.gapDp ?: gapDp,
)

/**
 * The spacing a single widget sets for itself, in dp. A null value follows the global one: [externalDp] is
 * the padding between the widget's content and the edge of its box, [gapDp] the space between its items.
 */
data class WidgetSpacing(val externalDp: Int? = null, val gapDp: Int? = null) {
    companion object {
        /** Own values, each kept within [PageSpacing.MIN_DP]..[PageSpacing.MAX_DP]; null stays null. */
        fun of(external: Int?, gap: Int?) =
            WidgetSpacing(external?.let(PageSpacing::coerce), gap?.let(PageSpacing::coerce))
    }
}
