package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.page.PageStep

/**
 * Calls [onSwipe] once a horizontal drag has moved 48dp from where it started, without waiting for the finger to lift: right to left is
 * [PageStep.NEXT], left to right is [PageStep.PREVIOUS]. Drags a child consumes (moving or resizing
 * an item) don't count. The Page changes at once, with no sliding animation, which suits e-ink.
 *
 * Pass a stable [onSwipe] (remembered): a new one restarts the gesture detector.
 */
fun Modifier.onHorizontalPageSwipe(onSwipe: (PageStep) -> Unit): Modifier = pointerInput(onSwipe) {
    val threshold = 48.dp.toPx()
    var dragged = 0f
    var turned = false
    detectHorizontalDragGestures(
        onDragStart = { dragged = 0f; turned = false },
        onHorizontalDrag = { change, dragAmount ->
            dragged += dragAmount
            change.consume()
            // Turns as soon as the finger has gone far enough, without waiting for it to lift.
            if (!turned && kotlin.math.abs(dragged) >= threshold) {
                turned = true
                onSwipe(if (dragged < 0) PageStep.NEXT else PageStep.PREVIOUS)
            }
        },
    )
}

/**
 * One dot per Page, the [current] one filled. Also carries the "Next page" / "Previous page"
 * accessibility actions, as the swipe itself has none.
 */
@Composable
internal fun PageIndicator(
    count: Int,
    current: Int,
    onStep: (PageStep) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onBackground
    val position = stringResource(R.string.page_position, current + 1, count)
    val next = stringResource(R.string.next_page)
    val previous = stringResource(R.string.previous_page)
    Row(
        horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
        modifier = modifier.semantics {
            contentDescription = position
            customActions = listOf(
                CustomAccessibilityAction(next) { onStep(PageStep.NEXT); true },
                CustomAccessibilityAction(previous) { onStep(PageStep.PREVIOUS); true },
            )
        },
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(8.dp)
                    .border(1.dp, color, CircleShape)
                    .background(if (index == current) color else Color.Transparent, CircleShape),
            )
        }
    }
}
