package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.withContext
import kotlin.math.sign

/**
 * Draws [content] for the Page at [index], sliding from the previous Page when [index] changes and
 * [slide] is on; with [slide] off the change is instant. [value] is what [content] draws for the
 * current Page (its items); the Page being left keeps the [value] it had.
 *
 * The slide runs at full speed whatever the window's animation scale: Reduce animations sets that
 * to 0, and Slide between pages is meant to work with it on.
 */
@Composable
internal fun <T> SlidingPages(
    index: Int,
    value: T,
    slide: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val settled = remember { Settled(index, value) }
    // The Page being left, from the frame the index changes until the slide ends.
    var outgoing by remember { mutableStateOf<Outgoing<T>?>(null) }
    var direction by remember { mutableIntStateOf(1) }
    val progress = remember { Animatable(1f) }
    val latestValue by rememberUpdatedState(value)

    SideEffect { if (settled.index == index) settled.value = value }

    LaunchedEffect(index) {
        if (settled.index == index) return@LaunchedEffect
        val left = Outgoing(settled.value)
        direction = sign((index - settled.index).toFloat()).toInt()
        settled.index = index
        settled.value = latestValue
        if (!slide) return@LaunchedEffect
        outgoing = left
        progress.snapTo(0f)
        withContext(FullSpeed) { progress.animateTo(1f, tween(SLIDE_MILLIS, easing = LinearOutSlowInEasing)) }
        outgoing = null
    }

    // Until the effect starts, the frame already shows the old Page at the start of the slide.
    val pending = if (settled.index != index && slide) Outgoing(settled.value) else null
    val leaving = outgoing ?: pending
    val fraction = if (outgoing != null) progress.value else 0f
    val dir = if (pending != null) sign((index - settled.index).toFloat()).toInt() else direction

    if (leaving == null) {
        Box(modifier) { content(value) }
    } else {
        Box(modifier.clipToBounds()) {
            Box(Modifier.graphicsLayer { translationX = -dir * fraction * size.width }) { content(leaving.value) }
            Box(Modifier.graphicsLayer { translationX = dir * (1f - fraction) * size.width }) { content(value) }
        }
    }
}

private class Settled<T>(var index: Int, var value: T)

private class Outgoing<T>(val value: T)

private object FullSpeed : MotionDurationScale {
    override val scaleFactor: Float get() = 1f
}

private const val SLIDE_MILLIS = 120
