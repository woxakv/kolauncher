package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Calls [onSwipeUp] when a vertical drag ends at least 48dp above where it
 * started. Drags that child elements consume (for example a long-press that
 * turned into a move) don't count. Applied from outside the Page body so the
 * Page's own content can change freely.
 */
fun Modifier.onSwipeUp(label: String, onSwipeUp: () -> Unit): Modifier = onVerticalSwipes(label, onSwipeUp)

/**
 * As [onSwipeUp], and also calls [onSwipeDown] (when given) when a vertical drag ends at least
 * 48dp below where it started. One detector serves both, so they never compete for the drag.
 * Pass stable lambdas (remembered): a new one restarts the gesture detector.
 */
fun Modifier.onVerticalSwipes(
    upLabel: String,
    onSwipeUp: () -> Unit,
    downLabel: String? = null,
    onSwipeDown: (() -> Unit)? = null,
): Modifier = this
    .semantics {
        customActions = listOfNotNull(
            CustomAccessibilityAction(upLabel) { onSwipeUp(); true },
            if (downLabel != null && onSwipeDown != null) CustomAccessibilityAction(downLabel) { onSwipeDown(); true } else null,
        )
    }
    .pointerInput(onSwipeUp, onSwipeDown) {
        val threshold = 48.dp.toPx()
        var dragged = 0f
        detectVerticalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                when {
                    dragged <= -threshold -> onSwipeUp()
                    dragged >= threshold -> onSwipeDown?.invoke()
                }
            },
            onVerticalDrag = { change, dragAmount ->
                dragged += dragAmount
                change.consume()
            },
        )
    }
