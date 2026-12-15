package io.github.woxakv.koreaderlauncher.presentation.volumekeys

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import io.github.woxakv.koreaderlauncher.domain.gestures.KeyAction
import io.github.woxakv.koreaderlauncher.domain.gestures.listScrollAmount
import kotlinx.coroutines.launch

/**
 * The screens that turn pages or scroll with the volume keys. The screen shown last takes the
 * keys; when it leaves, the one under it has them again.
 */
class VolumeKeyRegistry {
    private val handlers = ArrayList<(KeyAction) -> Unit>()

    internal fun register(handler: (KeyAction) -> Unit): () -> Unit {
        handlers += handler
        return { handlers.remove(handler) }
    }

    /** Gives [action] to the screen in front. False when no screen takes the keys. */
    fun dispatch(action: KeyAction): Boolean {
        val top = handlers.lastOrNull() ?: return false
        top(action)
        return true
    }
}

val LocalVolumeKeys = compositionLocalOf<VolumeKeyRegistry?> { null }

/** Takes NEXT and PREVIOUS (page turning) while this is on screen. */
@Composable
fun VolumeKeyHandler(onAction: (KeyAction) -> Unit) {
    val registry = LocalVolumeKeys.current ?: return
    val current by rememberUpdatedState(onAction)
    DisposableEffect(registry) {
        val unregister = registry.register { current(it) }
        onDispose { unregister() }
    }
}

/** One press scrolls a screenful less one row, and stops at the ends. */
@Composable
fun Modifier.volumeKeyScroll(state: ScrollState, rowPx: Int = 0): Modifier {
    var viewport by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    VolumeKeyHandler { action ->
        val amount = listScrollAmount(viewport, rowPx.takeIf { it > 0 } ?: (viewport / 8))
        val delta = when (action) {
            KeyAction.NEXT -> amount.toFloat()
            KeyAction.PREVIOUS -> -amount.toFloat()
            else -> return@VolumeKeyHandler
        }
        scope.launch { state.animateScrollBy(delta) }
    }
    return onSizeChanged { viewport = it.height }
}

/** The same for a lazy list: a row is the first visible item's height. */
@Composable
fun VolumeKeyScroll(state: LazyListState) {
    val scope = rememberCoroutineScope()
    VolumeKeyHandler { action ->
        val info = state.layoutInfo
        val row = info.visibleItemsInfo.firstOrNull()?.size ?: 0
        val amount = listScrollAmount(info.viewportSize.height, row)
        val delta = when (action) {
            KeyAction.NEXT -> amount.toFloat()
            KeyAction.PREVIOUS -> -amount.toFloat()
            else -> return@VolumeKeyHandler
        }
        scope.launch { state.animateScrollBy(delta) }
    }
}
