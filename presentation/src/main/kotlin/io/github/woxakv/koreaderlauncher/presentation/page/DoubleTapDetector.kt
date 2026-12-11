package io.github.woxakv.koreaderlauncher.presentation.page

import kotlin.math.hypot

/**
 * Spots a double-tap from single taps already delivered. Compose's own onDoubleTap holds every
 * single tap back until the double-tap timeout passes, which would slow opening a Clock or app on
 * the Page; this sees each tap as it happens and only says whether it completed a pair.
 */
class DoubleTapDetector(
    private val timeoutMillis: Long,
    private val slopPx: Float,
) {
    private var lastTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var pending = false

    /** Returns true when this tap is the second of a double-tap. */
    fun onTap(timeMillis: Long, x: Float, y: Float): Boolean {
        val isDouble = pending &&
            timeMillis - lastTime <= timeoutMillis &&
            hypot(x - lastX, y - lastY) <= slopPx
        pending = !isDouble
        lastTime = timeMillis
        lastX = x
        lastY = y
        return isDouble
    }

    /** Forgets the last tap, so the next one can only start a pair. */
    fun reset() {
        pending = false
    }
}
