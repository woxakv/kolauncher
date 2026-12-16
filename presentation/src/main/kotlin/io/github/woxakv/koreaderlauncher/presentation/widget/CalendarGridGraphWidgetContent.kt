package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.glance.LocalContext
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

// Kept at 12dp (matching the book/stats rows' own padding) rather than
// trimmed for the combined widget: this padding is breathing room around
// the bitmap within whatever box this section is given, not part of the
// column's fixed-height budget - the graph already claims 100% of the
// column's leftover space via defaultWeight(), so
// shrinking this doesn't free space for other sections, it only changes how
// close the heatmap sits to its own box edges. Left as-is for visual
// consistency with the rest of the widget.
private val CONTENT_PADDING = 12.dp

/**
 * Pure Glance content: no reference to MainActivity/KOReader package lookups
 * or any other Android component construction, so the tap action is passed
 * in rather than built here (only the app module has that context).
 */
@Composable
fun CalendarGridGraphWidgetContent(
    bitmap: Bitmap?,
    onClick: Action,
    // Semi-transparent by default (see WidgetPalette's
    // background) so the standalone widget stays readable against
    // a busy wallpaper - only takes effect here, since the Combined widget
    // always passes an explicit modifier and apply the same background once to
    // its own outer container instead.
    modifier: GlanceModifier = GlanceModifier.fillMaxSize().background(LocalWidgetPalette.current.background),
) {
    Box(
        modifier = modifier
            .padding(CONTENT_PADDING)
            .clickable(onClick),
    ) {
        if (bitmap == null) {
            WidgetText(
                text = LocalContext.current.getString(R.string.no_reading_data),
                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(14)),
                role = TextRole.CAPTION,
            )
            return@Box
        }

        // Fit fills the whole granted box and scales the bitmap to whatever
        // fits inside it, preserving aspect ratio - so it adapts safely to
        // any box size the widget ends up with, in either direction: a
        // taller box just letterboxes, a shorter one shrinks the image to
        // match, and neither case distorts or clips it. That's what makes
        // it safe to size these widgets purely from the outside (XML
        // min/max height, or the graph section's height in the combined
        // widget) without needing to compute an exact box here.
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = LocalContext.current.getString(R.string.reading_heatmap),
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}
