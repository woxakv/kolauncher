package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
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
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentBookUi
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
    // Default: scale the cover with however much room the launcher actually
    // granted, so hosts that hand out more than the declared minimum (250x100dp,
    // see currently_reading_widget_info.xml) don't leave dead whitespace. Only
    // meaningful when the widget sets SizeMode.Exact; the embedding widgets
    // (Combined / All Sources) pass explicit sizes and are unaffected.
    //
    // Each axis scales independently on purpose: this widget declares no
    // maxResizeHeight, so a height-only resize is the common case, and a shared
    // min()-derived factor would let an unchanged width suppress it entirely.
    // The box may then drift off 2:3, which is fine - ContentScale.Crop below
    // crops the source rather than distorting it.
    // Floor of 1.0 keeps the original tight-and-correct sizing on small hosts
    // (e.g. the Palma 2); 1.6 caps growth so the cover can't crowd out the text.
    coverWidth: Dp = 56.dp * (LocalSize.current.width / 250.dp).coerceIn(1.0f, 1.6f),
    coverHeight: Dp = 84.dp * (LocalSize.current.height / 100.dp).coerceIn(1.0f, 1.6f),
    contentPadding: Dp = 12.dp,
    emptyStateMessage: String = "Open KoLauncher to set up",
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
            .padding(contentPadding)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (book == null) {
            Text(
                text = emptyStateMessage,
                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = 14.sp),
            )
            return@Row
        }

        book.coverBitmap?.let { cover ->
            // The Bookshelf's cover, marks included, drawn whole into a 2:3 bitmap that fits the box.
            val context = LocalContext.current
            val density = context.resources.displayMetrics.density
            val widthPx = (min(coverWidth, coverHeight * (2f / 3f)).value * density).roundToInt().coerceAtLeast(2)
            // The theme says which pair of Paper and Ink is drawn; the text colour is only a guess, wrong for
            // light Ink on dark Paper in the Light theme.
            val dark = LocalWidgetDark.current ?: (LocalWidgetPalette.current.text.getColor(context).luminance() > 0.5f)
            val marks = book.coverMarks()
            val markedCover = remember(cover, widthPx, marks, dark) {
                coverBitmap(cover.asAndroidBitmap(), CoverSize(widthPx, widthPx * 3 / 2), marks, dark)
            }
            Image(
                provider = ImageProvider(markedCover),
                contentDescription = coverDescription(book.title, marks),
                modifier = GlanceModifier.width(coverWidth).height(coverHeight),
                contentScale = ContentScale.Fit,
            )
            Spacer(GlanceModifier.width(12.dp))
        }

        Column(modifier = GlanceModifier.fillMaxHeight()) {
            Text(
                text = book.title,
                style = TextStyle(color = LocalWidgetPalette.current.text, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                maxLines = titleAndAuthorMaxLines,
            )
            book.author?.let {
                Text(
                    text = it,
                    style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = 14.sp),
                    maxLines = titleAndAuthorMaxLines,
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = book.progressFraction,
                modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                color = LocalWidgetPalette.current.mark,
                backgroundColor = LocalWidgetPalette.current.progressTrack,
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = book.timeRemainingLabel?.let { "${book.percentLabel} · $it" } ?: book.percentLabel,
                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = 12.sp),
            )
            book.finishLabel?.let {
                Text(
                    text = it,
                    style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = 12.sp),
                )
            }
            if (book.totalPages > 0) {
                Text(
                    text = "${book.unitLabel} ${book.currentPage} of ${book.totalPages}",
                    style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = 12.sp),
                )
            }
        }
    }
}

/** A current book knows no series number. */
private fun CurrentBookUi.coverMarks() = CoverMarks(
    finished = progressFraction >= 1f,
    progress = progressFraction,
    pageCount = totalPages.takeIf { unitLabel == "Page" && it > 0 },
)
