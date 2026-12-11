package io.github.woxakv.koreaderlauncher.presentation.page

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapDetectorTest {

    private val detector = DoubleTapDetector(timeoutMillis = 300, slopPx = 50f)

    @Test
    fun `two quick taps close together are a double-tap`() {
        assertFalse(detector.onTap(timeMillis = 1_000, x = 100f, y = 100f))
        assertTrue(detector.onTap(timeMillis = 1_200, x = 120f, y = 110f))
    }

    @Test
    fun `taps too slow or too far apart are not`() {
        detector.onTap(timeMillis = 1_000, x = 100f, y = 100f)
        assertFalse(detector.onTap(timeMillis = 1_400, x = 100f, y = 100f))
        assertFalse(detector.onTap(timeMillis = 1_500, x = 300f, y = 100f))
    }

    @Test
    fun `a third tap starts over rather than making a second double-tap`() {
        detector.onTap(timeMillis = 1_000, x = 100f, y = 100f)
        assertTrue(detector.onTap(timeMillis = 1_100, x = 100f, y = 100f))
        assertFalse(detector.onTap(timeMillis = 1_200, x = 100f, y = 100f))
    }

    @Test
    fun `a tap elsewhere in between, such as on an item, breaks the pair`() {
        detector.onTap(timeMillis = 1_000, x = 100f, y = 100f)
        detector.reset()
        assertFalse(detector.onTap(timeMillis = 1_100, x = 100f, y = 100f))
    }
}
