package io.github.woxakv.koreaderlauncher.presentation.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClockSizesTest {
    @Test
    fun `a tall item shares its height between the time and a date`() {
        val sizes = clockSizes(heightPx = 400, timeOnlyPx = 240f, minDatePx = 30f)!!

        assertEquals(240f / 1.4f, sizes.timePx, 0.01f)
        assertEquals(240f / 1.4f * 0.4f, sizes.datePx, 0.01f)
    }

    @Test
    fun `the date never gets smaller than its floor`() {
        val sizes = clockSizes(heightPx = 150, timeOnlyPx = 90f, minDatePx = 30f)!!

        assertEquals(30f, sizes.datePx, 0f)
    }

    @Test
    fun `an item too short for both shows the time only`() {
        assertNull(clockSizes(heightPx = 50, timeOnlyPx = 30f, minDatePx = 30f))
        assertNotNull(clockSizes(heightPx = 60, timeOnlyPx = 30f, minDatePx = 30f))
    }
}
