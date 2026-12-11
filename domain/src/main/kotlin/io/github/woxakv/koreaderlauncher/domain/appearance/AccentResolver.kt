package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlin.math.pow
import kotlin.math.roundToInt

/** The optional Accent: Off (black and white with grays), the system's Material You colour, or a picked one. */
enum class AccentMode { OFF, SYSTEM, CUSTOM }

/** Marks (tabs, bars, fills) must pass 4.5:1 on Paper; accent used as text-sized type, 7:1 for e-ink. */
enum class AccentUse(val minContrast: Double) { MARK(4.5), TEXT(7.0) }

sealed interface ResolvedAccent {
    /** No accent: the interface stays black and white with grays. */
    data object None : ResolvedAccent

    /**
     * [color] is the accent after the contrast adjustment, [onAccent] the black or white that reads
     * on a fill of it, and [contrast] is [color] against Paper (Light) or Ink (Dark). Colours are
     * 0xRRGGBB, without alpha.
     */
    data class Colour(val color: Int, val onAccent: Int, val contrast: Double) : ResolvedAccent
}

/**
 * Turns the Accent setting into the colour to draw. Pure: the system colour and whether dynamic
 * colour exists are passed in. The accent is darkened in Light and lightened in Dark, by mixing
 * toward black or white so the hue is kept, only as far as the contrast needs. With a custom
 * [paper] and [ink] it is read against them instead.
 */
object AccentResolver {
    private const val PAPER_LIGHT = 0xFFFFFF
    private const val INK = 0x000000

    fun resolve(
        mode: AccentMode,
        systemColor: Int?,
        customColor: Int?,
        dark: Boolean,
        dynamicColorAvailable: Boolean,
        use: AccentUse = AccentUse.MARK,
        paper: Int? = null,
        ink: Int? = null,
    ): ResolvedAccent {
        val picked = when (mode) {
            AccentMode.OFF -> null
            AccentMode.SYSTEM -> if (dynamicColorAvailable) systemColor else null
            AccentMode.CUSTOM -> customColor
        } ?: return ResolvedAccent.None

        // The user's Paper and Ink stand in for white and black: the Accent is read against them.
        val background = paper ?: if (dark) INK else PAPER_LIGHT
        val color = adjust(picked and 0xFFFFFF, background, ink ?: if (dark) PAPER_LIGHT else INK, use.minContrast)
        return ResolvedAccent.Colour(color, onAccentFor(color), contrast(color, background))
    }

    /** The black or white that reads on a fill of [color] (0xRRGGBB), whichever has more contrast. */
    fun onAccentFor(color: Int): Int = if (contrast(color, PAPER_LIGHT) >= contrast(color, INK)) PAPER_LIGHT else INK

    /** A 0xRRGGBB (or ARGB) colour as opaque ARGB: the one place alpha is forced to FF. */
    fun opaque(rgb: Int): Int = 0xFF000000.toInt() or (rgb and 0xFFFFFF)

    /** System is offered only where dynamic colour exists (Android 12+); Custom and Off always are. */
    fun isAvailable(mode: AccentMode, dynamicColorAvailable: Boolean): Boolean =
        mode != AccentMode.SYSTEM || dynamicColorAvailable

    /** `#RRGGBB` or `RRGGBB`, any case, surrounding spaces ignored; null for anything else. */
    fun parseHex(text: String): Int? {
        val digits = text.trim().removePrefix("#")
        if (digits.length != 6 || !digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return digits.toInt(16)
    }

    fun formatHex(color: Int): String = "#%06X".format(color and 0xFFFFFF)

    /** WCAG contrast ratio of two 0xRRGGBB colours, 1..21. */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** WCAG relative luminance of a 0xRRGGBB colour. */
    fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val c = ((color shr shift) and 0xFF) / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** The smallest mix of [color] toward [target] that reaches [minContrast] on [background]. */
    private fun adjust(color: Int, background: Int, target: Int, minContrast: Double): Int {
        if (contrast(color, background) >= minContrast) return color
        var low = 0.0
        var high = 1.0
        repeat(24) {
            val mid = (low + high) / 2
            if (contrast(mix(color, target, mid), background) >= minContrast) high = mid else low = mid
        }
        return mix(color, target, high)
    }

    private fun mix(from: Int, to: Int, amount: Double): Int {
        fun channel(shift: Int): Int {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            return (a + (b - a) * amount).roundToInt().coerceIn(0, 255)
        }
        return (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
}
