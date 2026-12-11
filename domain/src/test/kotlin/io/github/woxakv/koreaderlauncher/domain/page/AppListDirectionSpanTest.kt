package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from an earlier launcher's direction/span tests: a vertical App List is one cell tall per slot
 * and takes its width from the grid; a horizontal one is the exact mirror.
 */
class AppListDirectionSpanTest {

    @Test
    fun `a horizontal list is one cell wide per slot, and never narrower than one`() {
        assertEquals(4, defaultAppListSpanXForSlots(4))
        assertEquals(8, defaultAppListSpanXForSlots(MAX_DEFAULT_SPAN_X))
        assertEquals(1, defaultAppListSpanXForSlots(1))
        assertEquals(1, defaultAppListSpanXForSlots(0))
    }

    @Test
    fun `a horizontal list takes its height from the grid, capped like the vertical one's width`() {
        assertEquals(5, defaultAppListSpanYForGrid(5))
        assertEquals(MAX_DEFAULT_SPAN_X, defaultAppListSpanYForGrid(20))
        assertEquals(1, defaultAppListSpanYForGrid(0))
    }

    @Test
    fun `the two directions are exact mirrors of each other`() {
        assertEquals(6, defaultAppListSpanY(6))
        assertEquals(6, defaultAppListSpanXForSlots(6))
        assertEquals(MAX_DEFAULT_SPAN_X, defaultAppListSpanX(12))
        assertEquals(MAX_DEFAULT_SPAN_X, defaultAppListSpanYForGrid(12))
    }

    @Test
    fun `a vertical list is one cell tall per slot, and never shorter than one`() {
        assertEquals(4, defaultAppListSpanY(4))
        // Slot count alone drives height, unlike width which is grid-capped.
        assertEquals(20, defaultAppListSpanY(20))
        assertEquals(1, defaultAppListSpanY(1))
        assertEquals(1, defaultAppListSpanY(0))
    }

    @Test
    fun `a vertical list takes its width from the grid, capped at MAX_DEFAULT_SPAN_X`() {
        assertEquals(5, defaultAppListSpanX(5))
        assertEquals(MAX_DEFAULT_SPAN_X, defaultAppListSpanX(20))
        assertEquals(1, defaultAppListSpanX(0))
    }
}
