package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.unit.ColorProvider
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent

/**
 * The Reading widgets' colours, the Ko gray tokens (see [widgetColours]). The
 * background is slightly see-through so text stays readable over a wallpaper without hiding it.
 */
data class WidgetPalette(
    val text: ColorProvider,
    val background: ColorProvider,
    val progressTrack: ColorProvider,
    /** Gray700: the page bar's label. */
    val secondaryText: ColorProvider,
    /** Progress fills: the accent, or ink with the accent off. */
    val mark: ColorProvider,
)

private fun provider(day: Int, night: Int) = ColorProvider(day = Color(day), night = Color(night))

/** The palette for the launcher's theme; Follow system lets the widget host pick day or night. */
fun widgetPalette(theme: ThemeMode, accent: WidgetAccent = WidgetAccent.NONE): WidgetPalette {
    val light = widgetColours(dark = false, accent = accent.light)
    val dark = widgetColours(dark = true, accent = accent.dark)
    val day = if (theme == ThemeMode.DARK) dark else light
    val night = if (theme == ThemeMode.LIGHT) light else dark
    return WidgetPalette(
        text = provider(day.text, night.text),
        background = provider(day.background, night.background),
        progressTrack = provider(day.progressTrack, night.progressTrack),
        secondaryText = provider(day.secondaryText, night.secondaryText),
        mark = provider(day.mark, night.mark),
    )
}

val LocalWidgetPalette = staticCompositionLocalOf { widgetPalette(ThemeMode.LIGHT) }

/**
 * Whether the widget is drawn dark, when known. Null (Follow system, which the widget host settles
 * per draw) leaves a drawing to work it out from the text colour.
 */
val LocalWidgetDark = staticCompositionLocalOf<Boolean?> { null }

/** The Reading text size factor (see ReadingTextSize); 1 draws each widget's own sizes. */
val LocalWidgetTextScale = staticCompositionLocalOf { 1f }

/**
 * The spacing a Reading widget draws with, in dp: External is the padding between its content and the edge of its
 * box (the horizontal value at the sides, the vertical one above and below), Gap the space between its items.
 */
data class WidgetSpacingLook(val externalHorizontalDp: Int = 0, val externalVerticalDp: Int = 0, val gapDp: Int = 0)

val LocalWidgetSpacing = staticCompositionLocalOf { WidgetSpacingLook() }

/** [base] sp, scaled by the Reading text size. */
@Composable
internal fun widgetSp(base: Int): TextUnit = (base * LocalWidgetTextScale.current).sp

@Composable
fun ReadingWidgetTheme(
    theme: ThemeMode,
    accent: WidgetAccent,
    dark: Boolean? = null,
    textScale: Float = 1f,
    text: WidgetTextLook = WidgetTextLook(),
    spacing: WidgetSpacingLook = WidgetSpacingLook(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalWidgetPalette provides widgetPalette(theme, accent),
        LocalWidgetDark provides dark,
        LocalWidgetTextScale provides textScale,
        LocalWidgetText provides text,
        LocalWidgetSpacing provides spacing,
        content = content,
    )
}
