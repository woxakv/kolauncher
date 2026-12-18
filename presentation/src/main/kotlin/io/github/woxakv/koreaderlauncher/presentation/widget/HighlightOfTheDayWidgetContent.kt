package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.LocalContext
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import io.github.woxakv.koreaderlauncher.domain.highlights.HighlightOfTheDay

// From this height up, the note and the book title join the highlighted text.
private val LARGE_MIN_HEIGHT = 130.dp

/** Draws [shown] on plates, so it reads on any wallpaper; [onClick] is its tap target. */
@Composable
fun HighlightOfTheDayWidgetContent(shown: HighlightOfTheDay, dark: Boolean, onClick: Action) {
    val large = LocalSize.current.height >= LARGE_MIN_HEIGHT
    val spacing = LocalWidgetSpacing.current
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .padding(horizontal = spacing.externalHorizontalDp.dp, vertical = spacing.externalVerticalDp.dp)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (shown) {
            is HighlightOfTheDay.Empty -> PlateText(shown.message.notice.text(LocalContext.current.resources), dark, fontSize = 14.sp, maxLines = 4, role = TextRole.SUPPORTING)
            is HighlightOfTheDay.Highlight -> {
                PlateText("“${shown.text}”", dark, fontSize = 14.sp, maxLines = if (large) 8 else 4, role = TextRole.QUOTE)
                if (large) {
                    shown.note?.let {
                        Spacer(GlanceModifier.height(spacing.gapDp.dp))
                        PlateText(it, dark, fontSize = 12.sp, maxLines = 3, role = TextRole.SUPPORTING)
                    }
                    Spacer(GlanceModifier.height(spacing.gapDp.dp))
                    PlateText(shown.bookTitle, dark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
