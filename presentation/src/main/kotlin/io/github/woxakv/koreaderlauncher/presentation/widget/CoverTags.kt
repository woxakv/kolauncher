package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings

/**
 * How large to draw a cover's tags (page count, series number) so that they are never bigger than the book
 * name next to the cover: 1 when they already fit, less when the cover is so large that its tags, a fixed
 * share of its width, would outgrow a label of [labelDp] (its size in sp times the system font scale).
 */
internal fun tagScaleFor(coverWidth: Dp, labelDp: Float): Float {
    if (coverWidth.value <= 0f) return 1f
    return (labelDp / (COVER_TEXT_SIZE * coverWidth.value)).coerceIn(0f, 1f)
}

/** How tall one line of a label is: it grows with the system font size and the Reading text size. */
internal fun plateLineHeight(fontScale: Float, textScale: Float): Dp =
    LINE_HEIGHT * fontScale.coerceAtLeast(1f) * textScale

/** The width of a cover bitmap, and whether its title is drawn under it. */
internal class CoverFit(val width: Dp, val titled: Boolean)

/**
 * The cover of a Bookshelf in a widget of [size] with [layout]: covers keep 2:3 and scale to fit their slot,
 * leaving room for the heading and the page bar, and for a title under them where they are wide enough.
 */
internal fun bookshelfCoverFit(
    size: DpSize,
    layout: BookshelfLayout,
    headingShown: Boolean,
    barHeight: Dp,
    lineHeight: Dp,
    /** Whether a title is drawn under each cover where there is room; Stacks have their names in their pictures. */
    titles: Boolean = true,
    headingLineHeight: Dp = lineHeight,
    spacing: WidgetSpacingLook = WidgetSpacingLook(),
): CoverFit {
    val gap = spacing.gapDp.dp
    val slotWidth = (size.width - spacing.externalHorizontalDp.dp * 2) / layout.columns
    val headingHeight = if (headingShown) headingLineHeight else 0.dp
    val slotHeight = (size.height - spacing.externalVerticalDp.dp * 2 - headingHeight - barHeight) / layout.rows
    // The Gap is kept between covers, across and down.
    fun fit(height: Dp) = min(slotWidth - gap, (height - gap) * (2f / 3f)).coerceAtLeast(1.dp)
    val titled = titles && fit(slotHeight - lineHeight) * COVER_ART_WIDTH >= MIN_TITLED_COVER_WIDTH
    return CoverFit(fit(if (titled) slotHeight - lineHeight else slotHeight), titled)
}

/** Where Next in series puts its details: beside the cover when there is room, otherwise under it. */
internal class NextInSeriesFit(val width: Dp, val detailsBeside: Boolean, val titled: Boolean)

internal fun nextInSeriesCoverFit(size: DpSize, lineHeight: Dp, hasStatus: Boolean, spacing: WidgetSpacingLook = WidgetSpacingLook()): NextInSeriesFit {
    val width = size.width - spacing.externalHorizontalDp.dp * 2
    val height = size.height - spacing.externalVerticalDp.dp * 2
    fun fit(coverHeight: Dp) = min(width, coverHeight * (2f / 3f)).coerceAtLeast(1.dp)
    val fullHeight = fit(height)
    if (width - fullHeight - spacing.gapDp.dp >= fullHeight) return NextInSeriesFit(fullHeight, detailsBeside = true, titled = false)
    // A status is all that tells the state apart, so it stays on covers too narrow for a title.
    val titled = if (hasStatus) height >= lineHeight * 3 else fit(height - lineHeight) * COVER_ART_WIDTH >= MIN_TITLED_COVER_WIDTH
    return NextInSeriesFit(if (titled) fit(height - lineHeight) else fullHeight, detailsBeside = false, titled = titled)
}

/** [tagScaleFor] for a Bookshelf in a widget of [size]: held to its titles, which are the book names. */
fun bookshelfTagScale(settings: BookshelfSettings, size: DpSize, textScale: Float, fontScale: Float): Float {
    val barHeight = if (settings.showSetBar) SetBarMetrics.of(settings.setBarSize).height else 0.dp
    val fit = bookshelfCoverFit(
        size = size,
        layout = settings.shownLayout,
        headingShown = settings.showHeading,
        barHeight = barHeight,
        lineHeight = plateLineHeight(fontScale, textScale),
        titles = settings.groupBy == GroupBy.NONE,
    )
    // Without a title under the cover the tags have no book name to be bigger than.
    return if (fit.titled) tagScaleFor(fit.width, WIDGET_CAPTION_SMALL.value * textScale * fontScale) else 1f
}

/** [tagScaleFor] for a Next in series in a widget of [size]: 14sp book name beside the cover, 12sp under it. */
fun nextInSeriesTagScale(settings: NextInSeriesSettings, size: DpSize, textScale: Float, fontScale: Float): Float {
    if (!settings.showCover) return 1f
    val fit = nextInSeriesCoverFit(size, plateLineHeight(fontScale, textScale), hasStatus = false)
    val label = when {
        fit.detailsBeside -> 14f
        fit.titled -> 12f
        else -> return 1f
    }
    return tagScaleFor(fit.width, label * textScale * fontScale)
}
