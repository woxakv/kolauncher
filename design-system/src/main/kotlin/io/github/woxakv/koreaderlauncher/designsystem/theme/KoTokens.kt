package io.github.woxakv.koreaderlauncher.designsystem.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The six named grays. Ink and Paper are the text and page colours; the rest are steps between.
 * Gray300 is decorative only (disabled, hairlines): it fails 3:1 on Paper. Dark mirrors Light.
 */
data class KoColors(
    val ink: Color,
    /** Secondary text and icons. */
    val gray700: Color,
    /** Outlines and tertiary text. */
    val gray500: Color,
    /** Decorative only. */
    val gray300: Color,
    /** Fills, tracks and row dividers. */
    val gray100: Color,
    val paper: Color,
) {
    companion object {
        /**
         * The grays of a theme with the given [paper] and [ink]: each is Ink mixed into Paper at a
         * fixed step. Black on white (and white on black) gives exactly [Light] (and [Dark]).
         */
        fun derive(paper: Color, ink: Color): KoColors {
            // Whole 8-bit channels, so black on white lands on exactly #444444 and the rest.
            fun step(inkShare: Float): Color {
                fun channel(a: Float, b: Float) = Math.round((a + (b - a) * inkShare) * 255f)
                return Color(
                    red = channel(paper.red, ink.red),
                    green = channel(paper.green, ink.green),
                    blue = channel(paper.blue, ink.blue),
                )
            }
            return KoColors(
                ink = ink,
                gray700 = step(11f / 15f),
                gray500 = step(3f / 5f),
                gray300 = step(2f / 5f),
                gray100 = step(2f / 15f),
                paper = paper,
            )
        }

        val Light = KoColors(
            ink = Color(0xFF000000),
            gray700 = Color(0xFF444444),
            gray500 = Color(0xFF666666),
            gray300 = Color(0xFF999999),
            gray100 = Color(0xFFDDDDDD),
            paper = Color(0xFFFFFFFF),
        )
        val Dark = KoColors(
            ink = Color(0xFFFFFFFF),
            gray700 = Color(0xFFBBBBBB),
            gray500 = Color(0xFF999999),
            gray300 = Color(0xFF666666),
            gray100 = Color(0xFF222222),
            paper = Color(0xFF000000),
        )
    }
}

/**
 * The optional Accent, already adjusted for contrast by the resolver: [color] for selected states,
 * progress and Primary fills, [onColor] the black or white that reads on a fill of it. Never used
 * for body text, outlines, backgrounds or dividers.
 */
data class KoAccent(val color: Color, val onColor: Color)

/** The Accent in effect, or null when it is Off (black and white with grays). */
val LocalKoAccent = staticCompositionLocalOf<KoAccent?> { null }

/** The grays of the current theme (Light or Dark). */
val LocalKoColors = staticCompositionLocalOf { KoColors.Light }

/** The 4dp spacing grid, shared with the widgets. */
object KoSpacing {
    val XS: Dp = 4.dp
    val S: Dp = 8.dp
    val M: Dp = 16.dp
    val L: Dp = 24.dp
    val XL: Dp = 32.dp
}

/** The Card fill the user picked, or null for Paper. Read it with [koCardFill]. */
val LocalKoCardFill = staticCompositionLocalOf<Color?> { null }

/** The background of Sections, cards, dialogs and menus: the Card fill, or Paper when none is set. */
@Composable
fun koCardFill(): Color = LocalKoCardFill.current ?: LocalKoColors.current.paper

/**
 * The corner radius and outline width in effect. The user can change both (Design tokens in
 * Settings); [KoShape] holds the defaults. An [outlineWidth] of 0 draws no outline.
 */
data class KoShapeTokens(
    val cornerRadius: Dp = KoShape.CornerRadius,
    val outlineWidth: Dp = KoShape.OutlineWidth,
    /** The drop shadow under cards; 0 draws none. */
    val shadow: Dp = 0.dp,
    /**
     * A drawn shadow instead of the soft one: the card's shape moved right and down, blurred, in [shadowColor]
     * (null is the Ink). Null draws the soft shadow of size [shadow].
     */
    val drawnShadow: DrawnShadow? = null,
)

/** See [KoShapeTokens.drawnShadow]. */
data class DrawnShadow(val offsetX: Dp, val offsetY: Dp, val blur: Dp, val color: Color?)

val LocalKoShape = staticCompositionLocalOf { KoShapeTokens() }

/** An outline in [color] as wide as the Border width token, or none when that is 0. */
@Composable
fun Modifier.koBorder(color: Color, shape: Shape): Modifier {
    val width = LocalKoShape.current.outlineWidth
    return if (width <= 0.dp) this else border(BorderStroke(width, color), shape)
}

object KoShape {
    /** The defaults of the two editable tokens. */
    val CornerRadius: Dp = 8.dp
    val OutlineWidth: Dp = 1.dp

    /** The line between rows: not part of the Border width token. */
    val DividerWidth: Dp = 1.dp

    /** The small corner of the 24dp checkbox mark and the numbered cells. */
    val SmallRadius: Dp = 4.dp
}
