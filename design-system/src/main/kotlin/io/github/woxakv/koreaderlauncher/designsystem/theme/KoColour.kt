package io.github.woxakv.koreaderlauncher.designsystem.theme

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A colour as hue (0 up to 360 degrees), saturation and value (both 0 to 1): the shape the colour
 * picker's wheel and brightness bar edit. [toRgb] and [KoHsv.Companion.of] convert to and from
 * 0xRRGGBB.
 */
data class KoHsv(val hue: Float, val saturation: Float, val value: Float) {

    /** This colour as 0xRRGGBB (no alpha). */
    fun toRgb(): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val chroma = v * s
        val x = chroma * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - chroma
        val (r, g, b) = when {
            h < 60f -> Triple(chroma, x, 0f)
            h < 120f -> Triple(x, chroma, 0f)
            h < 180f -> Triple(0f, chroma, x)
            h < 240f -> Triple(0f, x, chroma)
            h < 300f -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        fun channel(c: Float) = ((c + m) * 255f).roundToInt().coerceIn(0, 255)
        return (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    companion object {
        /** The hue, saturation and value of a 0xRRGGBB colour. A gray has hue 0. */
        fun of(rgb: Int): KoHsv {
            val r = ((rgb shr 16) and 0xFF) / 255f
            val g = ((rgb shr 8) and 0xFF) / 255f
            val b = (rgb and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val delta = max - min
            val hue = when {
                delta == 0f -> 0f
                max == r -> 60f * (((g - b) / delta) % 6f)
                max == g -> 60f * ((b - r) / delta + 2f)
                else -> 60f * ((r - g) / delta + 4f)
            }
            return KoHsv(
                hue = (hue + 360f) % 360f,
                saturation = if (max == 0f) 0f else delta / max,
                value = max,
            )
        }
    }
}

/** `#RRGGBB` or `RRGGBB`, any case, surrounding spaces ignored; null for anything else. */
fun parseHexColour(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != 6 || !digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    return digits.toInt(16)
}

fun formatHexColour(rgb: Int): String = "#%06X".format(rgb and 0xFFFFFF)
