package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver

/** The Ko grays of a theme; Dark mirrors Light. They follow a custom Paper and Ink (see [WidgetPaperInk]). */
private fun koColors(dark: Boolean) = WidgetPaperInk.colours(dark)

/**
 * The one five-step ramp of the Calendar graph and the Stats bitmaps, as ARGB: Gray100, Gray300,
 * Gray500, Gray700, Ink (Dark mirrors it, from near black to white). Index 0 is no activity.
 */
internal fun grayRamp(dark: Boolean): IntArray = koColors(dark).let {
    listOf(it.gray100, it.gray300, it.gray500, it.gray700, it.ink).map { c -> c.toArgb() }.toIntArray()
}

/** The Reading widgets' colours as ARGB. The fill is transparent (a widget shown as a card gets its fill from the card); [plate] is the paper of Word of the day's plate. */
internal data class WidgetColours(
    val text: Int,
    val secondaryText: Int,
    val background: Int,
    val plate: Int,
    val progressTrack: Int,
    /** Progress fills and marks: the accent when there is one, otherwise ink. The only accented colour. */
    val mark: Int,
)

private const val PAPER_ALPHA = 0xCC
/** [accent] is the resolved 0xRRGGBB accent for this theme, or null for none. */
internal fun widgetColours(dark: Boolean, accent: Int? = null): WidgetColours {
    val ko = koColors(dark)
    return WidgetColours(
        text = ko.ink.toArgb(),
        secondaryText = ko.gray700.toArgb(),
        background = android.graphics.Color.TRANSPARENT,
        plate = ko.paper.copy(alpha = PAPER_ALPHA / 255f).toArgb(),
        progressTrack = ko.gray100.toArgb(),
        mark = accent?.let(AccentResolver::opaque) ?: ko.ink.toArgb(),
    )
}

/**
 * Widget type follows the Ko roles by size and weight: 20sp bold (Section Header) for figures, 18sp
 * bold (Body) for headings, 16sp (Supporting), 14sp (Caption). Small widgets may use a 12sp caption.
 */
internal val WIDGET_CAPTION_SMALL = 12.sp
