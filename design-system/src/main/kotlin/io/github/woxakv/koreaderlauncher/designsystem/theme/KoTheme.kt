package io.github.woxakv.koreaderlauncher.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ink on Paper. Every Material role is set, so no component falls back to a tinted default
 * (menus, containers and variants included).
 */
internal fun koColorScheme(
    colors: KoColors,
    dark: Boolean,
    accent: KoAccent? = null,
    cardFill: Color = colors.paper,
): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent?.color ?: colors.ink,
        onPrimary = accent?.onColor ?: colors.paper,
        primaryContainer = colors.ink,
        onPrimaryContainer = colors.paper,
        inversePrimary = colors.paper,
        secondary = colors.ink,
        onSecondary = colors.paper,
        secondaryContainer = colors.ink,
        onSecondaryContainer = colors.paper,
        tertiary = colors.ink,
        onTertiary = colors.paper,
        tertiaryContainer = colors.ink,
        onTertiaryContainer = colors.paper,
        background = colors.paper,
        onBackground = colors.ink,
        surface = colors.paper,
        onSurface = colors.ink,
        surfaceVariant = colors.gray100,
        onSurfaceVariant = colors.gray700,
        surfaceTint = colors.ink,
        inverseSurface = colors.ink,
        inverseOnSurface = colors.paper,
        error = colors.ink,
        onError = colors.paper,
        errorContainer = colors.ink,
        onErrorContainer = colors.paper,
        outline = colors.gray500,
        outlineVariant = colors.gray100,
        surfaceBright = colors.paper,
        surfaceDim = colors.paper,
        // Menus, dialogs and sheets take the Card fill, like Sections do.
        surfaceContainer = cardFill,
        surfaceContainerHigh = cardFill,
        surfaceContainerHighest = cardFill,
        surfaceContainerLow = cardFill,
        surfaceContainerLowest = cardFill,
    )

private fun koShapes(cornerRadius: Dp) = RoundedCornerShape(cornerRadius).let {
    Shapes(extraSmall = it, small = it, medium = it, large = it, extraLarge = it)
}

/**
 * The launcher's theme: the Ko grays, 8dp shapes and five type roles feeding Material. Ripple is
 * always off.
 *
 * [darkTheme] picks the mirrored Dark grays. [fontFamily] replaces the system font in every text
 * style; [boldText] makes every style bold. [textScale] multiplies the system font scale, so every
 * sp size grows or shrinks, not only the typography styles. [reduceAnimations] is published as
 * [LocalReduceAnimations]. [accent] (null for Off) becomes Material primary and onPrimary, and
 * [LocalKoAccent]; it is independent of [darkTheme] and of the E-ink preset. A [paper] or [ink]
 * replaces the theme's white or black, and the grays follow (see [KoColors.derive]). [cornerRadius]
 * and [outlineWidth] are the user's Design tokens, and so is [cardFill] (Paper when null); the shapes and outlines of every Ko component
 * follow them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KoTheme(
    darkTheme: Boolean = false,
    fontFamily: FontFamily? = null,
    boldText: Boolean = false,
    textScale: Float = 1f,
    reduceAnimations: Boolean = false,
    accent: KoAccent? = null,
    paper: Color? = null,
    ink: Color? = null,
    cornerRadius: Dp = KoShape.CornerRadius,
    outlineWidth: Dp = KoShape.OutlineWidth,
    shadow: Dp = 0.dp,
    drawnShadow: DrawnShadow? = null,
    textSizes: KoTextSizes = KoTextSizes(),
    cardFill: Color? = null,
    roleFonts: Map<KoTextRole, FontFamily?> = emptyMap(),
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val base = if (darkTheme) KoColors.Dark else KoColors.Light
    val colors = if (paper == null && ink == null) base else KoColors.derive(paper ?: base.paper, ink ?: base.ink)
    CompositionLocalProvider(
        LocalRippleConfiguration provides null,
        LocalReduceAnimations provides reduceAnimations,
        LocalKoColors provides colors,
        LocalKoDarkTheme provides darkTheme,
        LocalKoShape provides KoShapeTokens(cornerRadius, outlineWidth, shadow, drawnShadow),
        LocalKoCardFill provides cardFill,
        LocalKoAccent provides accent,
        LocalDensity provides Density(density.density, density.fontScale * textScale),
    ) {
        MaterialTheme(
            colorScheme = koColorScheme(colors, darkTheme, accent, cardFill ?: colors.paper),
            shapes = koShapes(cornerRadius),
            typography = koTypography(fontFamily, boldText, textSizes, roleFonts),
            content = content,
        )
    }
}

/**
 * Whether the user asked for fewer animations. Screens that pick their own transitions (such as
 * navigation) check this. The activity also runs every Compose animation at zero duration while it
 * is on (ReduceAnimationsDurationScale), which covers Material components too.
 */
val LocalReduceAnimations = staticCompositionLocalOf { false }

/**
 * Whether the Dark theme is in effect. Not the same as dark colours: a custom Paper can be dark in
 * the Light theme, so screens ask this, not the luminance of the background.
 */
val LocalKoDarkTheme = staticCompositionLocalOf { false }
