package io.github.woxakv.koreaderlauncher.presentation.volumekeys

import android.view.KeyEvent
import android.view.Window
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.VolumeKey
import io.github.woxakv.koreaderlauncher.domain.gestures.volumeKeyAction

/**
 * Turns a volume button press into a step for the screen in front ([registry]). One press is one step:
 * a held key does not repeat. Some devices (Onyx) send a held key as a stream of instant down and up
 * taps about 200 ms apart instead of repeats, so a tap right after one of the same key counts as the
 * same press.
 */
class VolumeKeyDispatcher(
    private val registry: VolumeKeyRegistry,
    private val bindings: () -> GestureBindings,
) {
    private var lastKey: VolumeKey? = null
    private var lastTime = 0L

    /** True when the event was taken, so the system does not change the volume. */
    fun handle(window: Window, event: KeyEvent): Boolean {
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> VolumeKey.UP
            KeyEvent.KEYCODE_VOLUME_DOWN -> VolumeKey.DOWN
            else -> return false
        }
        // Left alone while the keyboard is open, so a text field keeps the volume keys' usual meaning.
        if (ViewCompat.getRootWindowInsets(window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true) return false
        val action = volumeKeyAction(bindings(), key) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val sameHold = key == lastKey && event.eventTime - lastTime < SAME_PRESS_MILLIS
            lastKey = key
            lastTime = event.eventTime
            if (!sameHold) registry.dispatch(action)
        }
        return true
    }

    private companion object {
        const val SAME_PRESS_MILLIS = 300L
    }
}
