package io.github.woxakv.koreaderlauncher.presentation.appearance

import androidx.compose.ui.MotionDurationScale

/**
 * The speed of every Compose animation in the launcher's window: 0 while Reduce animations is on,
 * so each animation (dialog content, menus, switches, progress indicators, AnimatedVisibility,
 * screen transitions) jumps straight to its end; otherwise the system's animator duration scale.
 *
 * MainActivity installs it in the window's recomposer, which makes it part of the coroutine
 * context every Compose animation runs in, dialogs and popups included.
 */
class ReduceAnimationsDurationScale(private val systemScale: () -> Float) : MotionDurationScale {

    @Volatile
    var reduceAnimations: Boolean = false

    override val scaleFactor: Float get() = if (reduceAnimations) 0f else systemScale()
}
