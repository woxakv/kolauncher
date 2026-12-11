package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * The reading contrast of a Paper and Ink pair. The launcher warns under [MIN_CONTRAST] and
 * offers [fixInk], but never blocks the colours. Colours are 0xRRGGBB.
 */
object PaperInk {
    /** WCAG AA for body text. */
    const val MIN_CONTRAST = 4.5

    fun contrast(paper: Int, ink: Int): Double = AccentResolver.contrast(paper, ink)

    fun isReadable(paper: Int, ink: Int): Boolean = contrast(paper, ink) >= MIN_CONTRAST

    /**
     * [ink] moved toward black or white, whichever reads better on [paper], by the least that
     * reaches [MIN_CONTRAST]. Black or white always reaches it on any Paper.
     */
    fun fixInk(paper: Int, ink: Int): Int {
        if (isReadable(paper, ink)) return ink
        val target = if (contrast(paper, BLACK) >= contrast(paper, WHITE)) BLACK else WHITE
        var low = 0.0
        var high = 1.0
        repeat(24) {
            val mid = (low + high) / 2
            if (isReadable(paper, mix(ink, target, mid))) high = mid else low = mid
        }
        return mix(ink, target, high)
    }

    private fun mix(from: Int, to: Int, amount: Double): Int {
        fun channel(shift: Int): Int {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            return Math.round(a + (b - a) * amount).toInt().coerceIn(0, 255)
        }
        return (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private const val BLACK = 0x000000
    private const val WHITE = 0xFFFFFF
}
