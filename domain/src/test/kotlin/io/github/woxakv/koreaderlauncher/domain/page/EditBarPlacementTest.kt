package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Test

class EditBarPlacementTest {
    @Test
    fun `a widget in the upper half keeps the bar at the bottom`() {
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 0, spanY = 2), rows = 8))
    }

    @Test
    fun `a widget in the lower half moves the bar to the top`() {
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 6, spanY = 2), rows = 8))
    }

    @Test
    fun `a widget on the last row moves the bar to the top`() {
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 7), rows = 8))
    }

    @Test
    fun `a widget ending in the upper half keeps the bar at the bottom`() {
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 2, spanY = 2), rows = 8))
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 0, spanY = 4), rows = 8))
    }

    @Test
    fun `a widget whose last row is in the lower half moves the bar to the top`() {
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 3, spanY = 2), rows = 8))
    }

    @Test
    fun `a widget spanning the middle but centred above it still clears its handle`() {
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 1, spanY = 4), rows = 8))
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 0, spanY = 5), rows = 8))
    }

    @Test
    fun `a full height widget puts the bar at the top, away from its handle`() {
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 0, spanY = 8), rows = 8))
    }

    @Test
    fun `odd grids split around the middle row`() {
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 3), rows = 7))
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 4), rows = 7))
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 4), rows = 9))
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 5), rows = 9))
    }

    @Test
    fun `small grids`() {
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 0), rows = 2))
        assertEquals(EditBarSide.TOP, editBarSide(item(0, 1), rows = 2))
        assertEquals(EditBarSide.BOTTOM, editBarSide(item(0, 0), rows = 1))
    }
}
