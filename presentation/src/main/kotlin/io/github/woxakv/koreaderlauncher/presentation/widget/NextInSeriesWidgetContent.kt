package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesView
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap

/** What a Next in series widget draws. */
sealed interface NextInSeriesUi {
    class Book(
        val book: ShelfBookUi,
        val series: String,
        val author: String? = null,
        /** The series number, and the note that the one before is missing. */
        val number: String? = null,
        /** Said in place of the title. */
        val status: String? = null,
    ) : NextInSeriesUi

    data class Empty(val message: LibraryMessage) : NextInSeriesUi
}

private const val SERIES_FINISHED = "Series finished"

/** Makes the cover bitmap; call it off the main thread and outside the composition. */
fun NextInSeriesView.toUi(size: CoverSize, dark: Boolean, accent: Int? = null): NextInSeriesUi = when (this) {
    is NextInSeriesView.Next -> {
        val missing = missingNumber?.let { "#$it missing" }
        NextInSeriesUi.Book(
            book = book.toUi(size, dark, accent, series, author, missing),
            series = series,
            author = author,
            number = listOfNotNull(book.marks.seriesNumber?.let(::seriesTag), missing)
                .joinToString(" · ")
                .ifEmpty { null },
        )
    }
    is NextInSeriesView.SeriesFinished -> NextInSeriesUi.Book(
        book = book.toUi(size, dark, accent, series, SERIES_FINISHED),
        series = series,
        status = SERIES_FINISHED,
    )
    is NextInSeriesView.Empty -> NextInSeriesUi.Empty(message)
}

/**
 * One cover. Where the space beside it is at least as wide as it is, the details go there; otherwise
 * the title goes under it. No panel, and the same plates as the Bookshelf. Only the cover and the
 * details are tappable, or the message when there is nothing to show.
 */
@Composable
fun NextInSeriesWidgetContent(
    ui: NextInSeriesUi,
    dark: Boolean,
    onTap: (WidgetTap) -> Action,
) {
    val frame = GlanceModifier.fillMaxSize().padding(LIBRARY_PADDING)
    when (ui) {
        is NextInSeriesUi.Empty -> LibraryMessageContent(ui.message, dark, onTap(ui.message.tap))

        is NextInSeriesUi.Book -> {
            val size = LocalSize.current
            val width = size.width - LIBRARY_PADDING * 2
            val height = size.height - LIBRARY_PADDING * 2
            val lineHeight = plateLineHeight()
            // The width of the whole cover bitmap, which keeps 2:3 and includes shadow and tags.
            fun fit(coverHeight: Dp) = min(width, coverHeight * (2f / 3f)).coerceAtLeast(1.dp)
            val fullHeight = fit(height)
            val tap = onTap(ui.book.tap)

            if (width - fullHeight - LIBRARY_GAP >= fullHeight) {
                Row(modifier = frame, verticalAlignment = Alignment.CenterVertically) {
                    Cover(ui.book, fullHeight, tap)
                    Spacer(GlanceModifier.width(LIBRARY_GAP))
                    Details(ui, lines = (height / lineHeight).toInt(), dark = dark, tap = tap)
                }
            } else {
                // A status is all that tells the state apart, so it stays on covers too narrow
                // for a title, across the whole widget.
                val titled = if (ui.status != null) {
                    height >= lineHeight * 3
                } else {
                    fit(height - lineHeight) * COVER_ART_WIDTH >= MIN_TITLED_COVER_WIDTH
                }
                val coverWidth = if (titled) fit(height - lineHeight) else fullHeight
                Column(
                    modifier = frame,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Cover(ui.book, coverWidth, tap)
                    if (titled) {
                        Box(
                            modifier = GlanceModifier
                                .width(if (ui.status != null) width else coverWidth)
                                .height(lineHeight),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlateText(ui.status ?: ui.book.title, dark, fontSize = WIDGET_CAPTION_SMALL)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cover(book: ShelfBookUi, width: Dp, tap: Action) {
    Image(
        provider = ImageProvider(book.cover),
        contentDescription = book.description,
        modifier = GlanceModifier.width(width).height(width * 1.5f).clickable(tap),
        contentScale = ContentScale.Fit,
    )
}

/** One detail; the lower the [rank], the longer it stays when there isn't room for all. */
private class Detail(val rank: Int, val text: String, val fontSize: Int = 12)

/** As many of the details as [lines] holds, each on its plate and in reading order. */
@Composable
private fun Details(ui: NextInSeriesUi.Book, lines: Int, dark: Boolean, tap: Action) {
    val details = listOfNotNull(
        Detail(rank = 1, text = ui.series),
        Detail(rank = 0, text = ui.status ?: ui.book.title, fontSize = 14),
        ui.author?.let { Detail(rank = 3, text = it) },
        ui.number?.let { Detail(rank = 2, text = it) },
    )
    val kept = details.sortedBy { it.rank }.take(lines.coerceAtLeast(1))
    Column(modifier = GlanceModifier.clickable(tap)) {
        details.filter { it in kept }.forEach { PlateText(it.text, dark, fontSize = it.fontSize.sp) }
    }
}
