package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * How the drop shadow under cards is drawn, on top of [AppearanceSettings.shadowDp] (its size;
 * 0 draws none). With every control at its default it is the soft elevation shadow. Setting any
 * one makes it a drawn shadow: the card's shape moved [offsetXDp] right and [offsetYDp] down, blurred by
 * [blurDp] (null follows the shadow size) and filled with [color] (0xRRGGBB; null is a dark gray).
 */
data class ShadowStyle(
    val offsetXDp: Int = 0,
    val offsetYDp: Int = 0,
    val blurDp: Int? = null,
    val color: Int? = null,
) {
    /** True when nothing is set, so the soft elevation shadow is drawn. */
    val isDefault: Boolean get() = this == ShadowStyle()

    /** The blur to draw with for a shadow of [sizeDp]. */
    fun blurFor(sizeDp: Int): Int = blurDp ?: sizeDp

    /** Every value held to its range; the colour loses its alpha. */
    fun coerced() = ShadowStyle(
        offsetXDp.coerceIn(0, MAX_OFFSET),
        offsetYDp.coerceIn(0, MAX_OFFSET),
        blurDp?.coerceIn(0, MAX_BLUR),
        color?.let { it and 0xFFFFFF },
    )

    companion object {
        const val MAX_OFFSET = 12
        const val MAX_BLUR = 12
    }
}
