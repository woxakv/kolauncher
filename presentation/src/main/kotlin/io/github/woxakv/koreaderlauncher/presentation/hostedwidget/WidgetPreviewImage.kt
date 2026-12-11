package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PREVIEW_HEIGHT = 110.dp

/** [provider]'s preview in a fixed-height box, so the list doesn't jump as previews load. */
@Composable
internal fun WidgetPreviewImage(host: LauncherWidgetHost, provider: WidgetProvider, modifier: Modifier = Modifier) {
    val preview by produceState<WidgetPreview?>(null, provider) {
        value = withContext(Dispatchers.IO) { host.preview(provider) }
    }
    Box(modifier.fillMaxWidth().height(PREVIEW_HEIGHT)) {
        when (val shown = preview) {
            null -> Unit
            is WidgetPreview.Picture -> AndroidView(
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_START
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                },
                update = { it.setImageDrawable(shown.drawable) },
                modifier = Modifier.fillMaxWidth().height(PREVIEW_HEIGHT),
            )
            is WidgetPreview.Layout -> AndroidView(
                factory = { context ->
                    // Another app's layout: if it can't be inflated, the row just stays blank.
                    val frame = FrameLayout(context)
                    runCatching {
                        frame.addView(RemoteViews(shown.packageName, shown.layoutId).apply(context, frame))
                    }.onFailure { Log.w("WidgetPreview", "Could not draw ${shown.packageName}'s preview", it) }
                    // Touches belong to the row, which picks the widget.
                    object : FrameLayout(context) {
                        override fun onInterceptTouchEvent(event: android.view.MotionEvent) = true
                        override fun onTouchEvent(event: android.view.MotionEvent) = false
                    }.apply { addView(frame) }
                },
                modifier = Modifier.fillMaxWidth().height(PREVIEW_HEIGHT),
            )
        }
    }
}
