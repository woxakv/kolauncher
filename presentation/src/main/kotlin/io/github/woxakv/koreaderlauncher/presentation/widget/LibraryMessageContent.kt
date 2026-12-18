package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import io.github.woxakv.koreaderlauncher.presentation.language.text
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage

/**
 * What a Library widget with nothing to show draws: its message on a plate in the middle. Only the
 * plate is tappable, with [onClick] doing what the message's tap says.
 */
@Composable
fun LibraryMessageContent(message: LibraryMessage, dark: Boolean, onClick: Action) {
    Box(modifier = GlanceModifier.fillMaxSize().padding(horizontal = LocalWidgetSpacing.current.externalHorizontalDp.dp, vertical = LocalWidgetSpacing.current.externalVerticalDp.dp), contentAlignment = Alignment.Center) {
        PlateText(message.notice.text(LocalContext.current.resources), dark, fontSize = 14.sp, maxLines = 4, modifier = GlanceModifier.clickable(onClick))
    }
}
