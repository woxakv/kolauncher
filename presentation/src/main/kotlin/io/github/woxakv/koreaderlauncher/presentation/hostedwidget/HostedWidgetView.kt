package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHostView
import android.content.Context
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dagger.hilt.android.EntryPointAccessors
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import kotlin.math.abs

/**
 * A Hosted widget drawn by its app. While [interactive], touches go to the widget, except a
 * long-press, which calls [onLongPress] (to start editing). While not interactive (the Page is
 * being edited) the widget ignores touches so the grid can select, move and resize it.
 */
@Composable
fun HostedWidgetView(
    widget: HostedWidget,
    interactive: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val host = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, LauncherWidgetHostEntryPoint::class.java)
            .launcherWidgetHost()
    }
    val info = remember(widget.appWidgetId) { host.providerInfo(widget.appWidgetId) }
    if (info == null) {
        UnavailableWidget(widget, modifier)
        return
    }
    val density = LocalDensity.current
    val hostView = remember(widget.appWidgetId) { arrayOfNulls<AppWidgetHostView>(1) }

    AndroidView(
        factory = { viewContext ->
            HostedWidgetFrame(viewContext).apply {
                addView(host.createView(viewContext, widget.appWidgetId, info).also { hostView[0] = it })
            }
        },
        update = { frame ->
            frame.interactive = interactive
            frame.onLongPress = onLongPress
        },
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                val view = hostView[0] ?: return@onSizeChanged
                with(density) { host.updateSize(view, size.width.toDp().value, size.height.toDp().value) }
            },
    )
}

@Composable
private fun UnavailableWidget(widget: HostedWidget, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .padding(4.dp),
    ) {
        Text(
            "Widget unavailable\n${widget.provider.packageName}",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Holds an [AppWidgetHostView]. Detects a long-press itself, since the widget would otherwise eat
 * every touch, and cancels the widget's own handling of that gesture.
 */
@SuppressLint("ViewConstructor")
internal class HostedWidgetFrame(context: Context) : FrameLayout(context) {
    var interactive = true
    var onLongPress: () -> Unit = {}

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressed = false
    private val longPressCheck = Runnable {
        longPressed = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        cancelChildren()
        onLongPress()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (!interactive) {
            removeCallbacks(longPressCheck)
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressed = false
                downX = event.x
                downY = event.y
                postDelayed(longPressCheck, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE ->
                if (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop) removeCallbacks(longPressCheck)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(longPressCheck)
        }
        if (longPressed) return true
        super.dispatchTouchEvent(event)
        // Claim the gesture even where the widget has no click target, so a long-press there still works.
        return true
    }

    private fun cancelChildren() {
        val now = SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressCheck)
        super.onDetachedFromWindow()
    }
}
