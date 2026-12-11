package io.github.woxakv.koreaderlauncher.presentation.appearance

import org.junit.Assert.assertEquals
import org.junit.Test

class ReduceAnimationsDurationScaleTest {

    private var systemScale = 1f
    private val scale = ReduceAnimationsDurationScale { systemScale }

    @Test
    fun `animations run at the system's speed until Reduce animations is on`() {
        assertEquals(1f, scale.scaleFactor)

        systemScale = 0.5f
        assertEquals(0.5f, scale.scaleFactor)
    }

    @Test
    fun `with Reduce animations on, every animation jumps to its end`() {
        scale.reduceAnimations = true
        assertEquals(0f, scale.scaleFactor)

        scale.reduceAnimations = false
        assertEquals(1f, scale.scaleFactor)
    }
}
