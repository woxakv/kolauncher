package io.github.woxakv.koreaderlauncher.domain.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeKeysTest {

    private val on = GestureBindings(volumeKeys = true)

    @Test
    fun `the keys are left to the system until Volume keys is on`() {
        assertNull(volumeKeyAction(GestureBindings(), VolumeKey.DOWN))
        assertNull(volumeKeyAction(GestureBindings(volumeKeysReversed = true), VolumeKey.UP))
    }

    @Test
    fun `volume down is next and volume up is previous, until reversed`() {
        assertEquals(KeyAction.NEXT, volumeKeyAction(on, VolumeKey.DOWN))
        assertEquals(KeyAction.PREVIOUS, volumeKeyAction(on, VolumeKey.UP))

        val reversed = on.copy(volumeKeysReversed = true)
        assertEquals(KeyAction.NEXT, volumeKeyAction(reversed, VolumeKey.UP))
        assertEquals(KeyAction.PREVIOUS, volumeKeyAction(reversed, VolumeKey.DOWN))
    }

    @Test
    fun `the Pages stop at the first and the last`() {
        assertEquals(1, stepPage(0, 3, KeyAction.NEXT))
        assertEquals(2, stepPage(2, 3, KeyAction.NEXT))
        assertEquals(0, stepPage(0, 3, KeyAction.PREVIOUS))
        assertEquals(1, stepPage(2, 3, KeyAction.PREVIOUS))
        assertEquals(0, stepPage(0, 1, KeyAction.NEXT))
    }

    @Test
    fun `a list scrolls a screenful less one row, and always at least a row`() {
        assertEquals(920, listScrollAmount(viewportPx = 1000, rowPx = 80))
        assertEquals(80, listScrollAmount(viewportPx = 100, rowPx = 80))
        assertEquals(1, listScrollAmount(viewportPx = 0, rowPx = 0))
    }

    @Test
    fun `the gesture settings default to off`() {
        assertFalse(GestureBindings().volumeKeys)
        assertFalse(GestureBindings().volumeKeysReversed)
    }
}
