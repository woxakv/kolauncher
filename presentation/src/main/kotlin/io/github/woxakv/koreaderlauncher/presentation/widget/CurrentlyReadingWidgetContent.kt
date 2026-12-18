package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.woxakv.koreaderlauncher.domain.library.CoverMarks
import io.github.woxakv.koreaderlauncher.domain.library.CoverSizeChoice
import io.github.woxakv.koreaderlauncher.domain.library.CurrentlyReadingCover
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentBookUi
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.finishLabel
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.pageLabel
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.percentLabel
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.remainingLabel
import kotlin.math.roundToInt

/**
 * Pure Glance content: no reference to MainActivity/KOReader package
 * lookups or any other Android component construction, so the tap action is
 * passed in rather than built here (only the app module has that context).
 */
@Composable
fun CurrentlyReadingWidgetContent(
    book: CurrentBookUi?,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier.fillMaxSize().background(LocalWidgetPalette.current.background),
    // The cover grows with however much room the launcher actually granted (SizeMode.Exact), by the
    // widget's Cover size; see CurrentlyReadingCover. A small host keeps the original 56x84dp
    // (e.g. the Palma 2).
    coverSize: CoverSizeChoice = CoverSizeChoice.AUTO,
    showCover: Boolean = true,
    horizontalPadding: Dp = LocalWidgetSpacing.current.externalHorizontalDp.dp,
    verticalPadding: Dp = LocalWidgetSpacing.current.externalVerticalDp.dp,
    // The space between the title, author, progress bar and the lines under it.
    gap: Dp = LocalWidgetSpacing.current.gapDp.dp,
    coverWidth: Dp = CurrentlyReadingCover.box(
        LocalSize.current.width.value,
        LocalSize.current.height.value,
        coverSize,
        verticalPadding.value,
    ).widthDp.dp,
    coverHeight: Dp = CurrentlyReadingCover.box(
        LocalSize.current.width.value,
        LocalSize.current.height.value,
        coverSize,
        verticalPadding.value,
    ).heightDp.dp,
    emptyStateMessage: String = LocalContext.current.getString(R.string.open_to_set_up),
    // Unbounded by default; a caller short on height can cap the lines.
    titleAndAuthorMaxLines: Int = Int.MAX_VALUE,
) {
    Row(
        // A background is back (see WidgetPalette) - semi-transparent
        // rather than the old opaque white, and applied via `modifier`
        // (which always fills the allotted bounds) rather than a separate
        // draw step, so it doesn't reintroduce the old gap/border artifact
        // that came from not fully filling the bounds.
        modifier = modifier
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (book == null) {
            WidgetText(
                text = emptyStateMessage,
                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(14)),
                role = TextRole.SUPPORTING,
            )
            return@Row
        }

        book.coverBitmap?.takeIf { showCover }?.let { cover ->
            // The Bookshelf's cover, marks included, drawn whole into a 2:3 bitmap that fits the box.
            val context = LocalContext.current
            val density = context.resources.displayMetrics.density
            val widthPx = (min(coverWidth, coverHeight * (2f / 3f)).value * density).roundToInt().coerceAtLeast(2)
            // The theme says which pair of Paper and Ink is drawn; the text colour is only a guess, wrong for
            // light Ink on dark Paper in the Light theme.
            val dark = LocalWidgetDark.current ?: (LocalWidgetPalette.current.text.getColor(context).luminance() > 0.5f)
            val marks = book.coverMarks()
            // The tags on the cover are never bigger than the title (16sp) next to it.
            val coverDp = min(coverWidth, coverHeight * (2f / 3f))
            val titleScale = LocalWidgetTextScale.current * LocalWidgetText.current.factor(TextRole.SECTION_HEADER)
            val typeface = LocalWidgetText.current.typeface(TextRole.CAPTION)
            val tag = tagScaleFor(coverDp, 16f * titleScale * context.resources.configuration.fontScale)
            val markedCover = remember(cover, widthPx, marks, dark, tag, typeface) {
                coverBitmap(cover.asAndroidBitmap(), CoverSize(widthPx, widthPx * 3 / 2, tag, density, typeface), marks, dark)
            }
            Image(
                provider = ImageProvider(markedCover),
                contentDescription = coverDescription(context.resources, book.title, marks),
                modifier = GlanceModifier.width(coverWidth).height(coverHeight),
                contentScale = ContentScale.Fit,
            )
            Spacer(GlanceModifier.width(12.dp))
        }

        // What is left of the widget beside the cover: the room a Custom font's text wraps within.
        val besideCover = if (book.coverBitmap != null && showCover) min(coverWidth, coverHeight * (2f / 3f)) + 12.dp else 0.dp
        val textRoom = (LocalSize.current.width - horizontalPadding * 2 - besideCover).coerceAtLeast(40.dp)
        // Centred beside the cover, as Next in series centres its details.
        Column(modifier = GlanceModifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            WidgetText(
                text = book.title,
                style = TextStyle(color = LocalWidgetPalette.current.text, fontWeight = FontWeight.Bold, fontSize = widgetSp(16)),
                role = TextRole.SECTION_HEADER,
                maxLines = titleAndAuthorMaxLines,
                maxWidth = textRoom,
            )
            book.author?.let {
                Column {
                    Spacer(GlanceModifier.height(gap))
                    WidgetText(
                        text = it,
                        style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(14)),
                        role = TextRole.SUPPORTING,
                        maxLines = titleAndAuthorMaxLines,
                        maxWidth = textRoom,
                    )
                }
            }
            val resources = LocalContext.current.resources
            Spacer(GlanceModifier.height(gap))
            LinearProgressIndicator(
                progress = book.progressFraction,
                modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                color = LocalWidgetPalette.current.mark,
                backgroundColor = LocalWidgetPalette.current.progressTrack,
            )
            Spacer(GlanceModifier.height(gap))
            WidgetText(
                text = listOfNotNull(book.percentLabel(resources), book.remainingLabel(resources)).joinToString(" · "),
                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(12)),
                role = TextRole.CAPTION,
                maxWidth = textRoom,
            )
            book.finishLabel(resources)?.let {
                Column {
                    Spacer(GlanceModifier.height(gap))
                    WidgetText(
                        text = it,
                        style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(12)),
                        role = TextRole.CAPTION,
                        maxWidth = textRoom,
                    )
                }
            }
            if (book.totalPages > 0) {
                Column {
                    Spacer(GlanceModifier.height(gap))
                    WidgetText(
                        text = book.pageLabel(resources),
                        style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(12)),
                        role = TextRole.CAPTION,
                        maxWidth = textRoom,
                    )
                }
            }
        }
    }
}

/** A current book knows no series number. */
internal fun CurrentBookUi.coverMarks() = CoverMarks(
    finished = progressFraction >= 1f,
    progress = progressFraction,
    pageCount = totalPages.takeIf { it > 0 },
)
