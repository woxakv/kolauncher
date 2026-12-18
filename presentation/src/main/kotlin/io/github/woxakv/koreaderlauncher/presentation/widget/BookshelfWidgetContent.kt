package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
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
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.SetBarSize
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap

/** The bar under the covers when there are several sets, in one of the [SetBarSize]s: arrows with a generous tap area. */
internal data class SetBarMetrics(val height: Dp, val arrowWidth: Dp, val labelSp: Float, val arrowSp: Float) {
    companion object {
        fun of(size: SetBarSize): SetBarMetrics {
            val scale = size.scale
            return SetBarMetrics(
                height = 40.dp * scale,
                // The tap area grows with the bar, never below its Small size.
                arrowWidth = 56.dp * scale,
                labelSp = 14f * scale,
                arrowSp = 22f * scale,
            )
        }
    }
}

internal val LINE_HEIGHT = 18.dp
private val TITLE_PLATE_PADDING = 3.dp

/** Covers narrower than this get no title, so that they stay legible. */
internal val MIN_TITLED_COVER_WIDTH = 56.dp

/**
 * The Bookshelf's covers in the rows and columns of [layout], whatever the widget's size: covers keep
 * 2:3 and scale to fit. There is no panel: covers and text sit straight on the wallpaper or the Card.
 * A heading, if any, takes its height from the covers. Only a cover is tappable, or the message that
 * stands in for the covers. When there is more than one set of books, a bar under the covers reads
 * `‹   Page 1 of 5   ›` (a set is called a "page" on screen); its arrows ask [onSet] for the previous
 * or next set, wrapping from the first to the last and back, and never open a book.
 */
@Composable
fun BookshelfWidgetContent(
    shelf: BookshelfUi,
    layout: BookshelfLayout,
    showSetBar: Boolean,
    setBarSize: SetBarSize,
    dark: Boolean,
    onTap: (WidgetTap) -> Action,
    onSet: (Int) -> Action,
) {
    val spacing = LocalWidgetSpacing.current
    val frame = GlanceModifier.fillMaxSize().padding(horizontal = spacing.externalHorizontalDp.dp, vertical = spacing.externalVerticalDp.dp)
    when (shelf) {
        is BookshelfUi.Empty -> LibraryMessageContent(shelf.message, dark, onTap(shelf.message.tap))

        is BookshelfUi.Books -> {
            val size = LocalSize.current
            val bar = SetBarMetrics.of(setBarSize)
            val barShown = showSetBar && shelf.totalSets > 1
            val barHeight = if (barShown) bar.height else 0.dp
            // A title or the heading: one line of text, each in its own size.
            val lineHeight = plateLineHeight()
            val headingLineHeight = plateLineHeight(TextRole.SECTION_HEADER)
            val headingHeight = if (shelf.heading != null) headingLineHeight else 0.dp
            // The width of the whole cover bitmap, which keeps 2:3 and includes shadow and tags.
            val fit = bookshelfCoverFit(size, layout, shelf.heading != null, barHeight, lineHeight, titles = shelf.titlesShown, headingLineHeight = headingLineHeight, spacing = spacing)
            val titled = fit.titled
            val coverWidth = fit.width
            val coverHeight = coverWidth * 1.5f

            Column(modifier = frame) {
                Column(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
                    shelf.heading?.let { heading ->
                        Box(
                            modifier = GlanceModifier.fillMaxWidth().height(headingHeight),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            PlateText(heading, dark, fontSize = WIDGET_CAPTION_SMALL, fontWeight = FontWeight.Bold, role = TextRole.SECTION_HEADER)
                        }
                    }
                    repeat(layout.rows) { row ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(layout.columns) { column ->
                                val book = shelf.books.getOrNull(row * layout.columns + column)
                                Column(
                                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (book != null) {
                                        Image(
                                            provider = ImageProvider(book.cover),
                                            contentDescription = book.description,
                                            modifier = GlanceModifier.width(coverWidth).height(coverHeight)
                                                .clickable(onTap(book.tap)),
                                            contentScale = ContentScale.Fit,
                                        )
                                        if (titled && book.titleShown) {
                                            Box(
                                                modifier = GlanceModifier.width(coverWidth).height(lineHeight),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                // Filling the cover's width is what lets a long title end in an ellipsis.
                                                PlateText(
                                                    book.title,
                                                    dark,
                                                    fontSize = WIDGET_CAPTION_SMALL,
                                                    modifier = GlanceModifier.fillMaxWidth(),
                                                    maxWidth = coverWidth,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (barShown) {
                    SetBar(shelf, bar, dark, onSet)
                }
            }
        }
    }
}

/** `‹   Page 1 of 5   ›` under the covers; both arrows are always there, as the sets wrap. */
@Composable
private fun SetBar(shelf: BookshelfUi.Books, bar: SetBarMetrics, dark: Boolean, onSet: (Int) -> Action) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(bar.height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SetArrow("\u2039", LocalContext.current.getString(R.string.previous_page), bar, dark, onSet(shelf.previousSet))
        WidgetText(
            text = LocalContext.current.getString(R.string.page_of, shelf.set + 1, shelf.totalSets),
            style = TextStyle(color = ColorProvider(Color(widgetColours(dark).secondaryText)), fontSize = bar.labelSp.sp, textAlign = TextAlign.Center),
            role = TextRole.CAPTION,
            maxLines = 1,
        )
        SetArrow("\u203A", LocalContext.current.getString(R.string.next_page), bar, dark, onSet(shelf.nextSet))
    }
}

@Composable
private fun SetArrow(glyph: String, description: String, bar: SetBarMetrics, dark: Boolean, action: Action) {
    Box(
        modifier = GlanceModifier.width(bar.arrowWidth).fillMaxHeight().semantics { contentDescription = description }
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = TextStyle(
                color = ColorProvider(Color(widgetColours(dark).text)),
                fontSize = bar.arrowSp.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

/** The height of one line of a label, which grows with the font size setting. */
@Composable
internal fun plateLineHeight(role: TextRole = TextRole.CAPTION): Dp = plateLineHeight(
    LocalContext.current.resources.configuration.fontScale,
    LocalWidgetTextScale.current * LocalWidgetText.current.factor(role),
)

/**
 * One line of text beside or under a cover, drawn straight on the Page (or the Card). Ellipsised past
 * [maxLines].
 */
@Composable
internal fun PlateText(
    text: String,
    dark: Boolean,
    fontSize: TextUnit,
    maxLines: Int = 1,
    modifier: GlanceModifier = GlanceModifier,
    fontWeight: FontWeight = FontWeight.Normal,
    maxWidth: Dp? = null,
    role: TextRole = TextRole.CAPTION,
) {
    WidgetText(
        text = text,
        role = role,
        modifier = modifier.padding(horizontal = TITLE_PLATE_PADDING),
        style = TextStyle(
            color = ColorProvider(Color(widgetColours(dark).text)),
            fontSize = fontSize * LocalWidgetTextScale.current,
            textAlign = TextAlign.Center,
            fontWeight = fontWeight,
        ),
        maxLines = maxLines,
        maxWidth = maxWidth,
    )
}
