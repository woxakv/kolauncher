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
            .padding(horizontal = LocalWidgetSpacing.current.externalHorizontalDp.dp, vertical = LocalWidgetSpacing.current.externalVerticalDp.dp)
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
