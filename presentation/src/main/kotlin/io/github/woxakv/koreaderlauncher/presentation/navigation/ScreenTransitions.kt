package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

/** How screens come and go in AppNavHost. */
internal data class ScreenTransitions(val enter: EnterTransition, val exit: ExitTransition)

/**
 * NavHost's default cross-fade, or an instant cut when Reduce animations is on (each fade frame
 * is a separate refresh on e-ink).
 */
internal fun screenTransitions(reduceAnimations: Boolean): ScreenTransitions =
    if (reduceAnimations) {
        ScreenTransitions(EnterTransition.None, ExitTransition.None)
    } else {
        ScreenTransitions(fadeIn(tween(FADE_MILLIS)), fadeOut(tween(FADE_MILLIS)))
    }

private const val FADE_MILLIS = 700
