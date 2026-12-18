package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentBookUi
import kotlin.math.roundToInt


/**
 * Only the cover of the current book, as large as the widget lets it be (2:3, centred), with the same
 * marks as the Bookshelf's covers, held to the size of a 16sp label so they stop growing on a large cover. Tapping it opens the book. [emptyStateMessage] is said when there
 * is no current book or it has no cover.
 */
@Composable
fun CurrentCoverWidgetContent(
    book: CurrentBookUi?,
    onClick: Action,
    emptyStateMessage: String = LocalContext.current.getString(R.string.open_to_set_up),
) {
    val cover = book?.coverBitmap
    val spacing = LocalWidgetSpacing.current
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = spacing.externalHorizontalDp.dp, vertical = spacing.externalVerticalDp.dp).clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (book == null || cover == null) {
            WidgetText(
                text = if (book == null) emptyStateMessage else LocalContext.current.getString(R.string.no_cover_for, book.title),
                style = TextStyle(
                    color = LocalWidgetPalette.current.text,
                    fontSize = widgetSp(14),
                    textAlign = TextAlign.Center,
                ),
                role = TextRole.CAPTION,
            )
            return@Box
        }
        val size = LocalSize.current
        val available = size.width - spacing.externalHorizontalDp.dp * 2
        val availableHeight = size.height - spacing.externalVerticalDp.dp * 2
        val width = min(available, availableHeight * (2f / 3f)).coerceAtLeast(1.dp)
        val context = LocalContext.current
        val screen = context.resources.displayMetrics
        // The bitmap is held to what one widget may weigh, whatever the widget's size.
        val maxPx = coverSize(screen.widthPixels, screen.heightPixels, covers = 1).width
        val widthPx = (width.value * screen.density).roundToInt().coerceIn(2, maxPx)
        val dark = LocalWidgetDark.current ?: (LocalWidgetPalette.current.text.getColor(context).luminance() > 0.5f)
        val marks = book.coverMarks()
        // No book name sits beside this cover, so its tags are held to a 16sp label like Currently Reading's.
        val look = LocalWidgetText.current
        val typeface = look.typeface(TextRole.CAPTION)
        val tag = (tagScaleFor(width, 16f * LocalWidgetTextScale.current * look.factor(TextRole.CAPTION) * context.resources.configuration.fontScale) / 0.05f)
            .roundToInt() * 0.05f
        val marked = remember(cover, widthPx, marks, dark, tag, typeface) {
            coverBitmap(cover.asAndroidBitmap(), CoverSize(widthPx, widthPx * 3 / 2, tag, screen.density, typeface), marks, dark)
        }
        Image(
            provider = ImageProvider(marked),
            contentDescription = coverDescription(context.resources, book.title, marks),
            modifier = GlanceModifier.width(width).height(width * 1.5f),
            contentScale = ContentScale.Fit,
        )
    }
}
