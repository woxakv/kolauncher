package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins [applyStacking]: what each of the four stacking actions does to a Page's zIndex values.
 *
 * Ported from an earlier launcher, where items were mutable and found by identity. Here items are immutable
 * and addressed by id, so "nothing changed" is the very same list coming back.
 */
class StackingTest {

    /** Ids in paint order, bottom first: ascending zIndex, ties in list order. */
    private fun paintOrder(items: List<PageItem>): List<String> = items.sortedBy { it.zIndex }.map { it.id }

    private fun List<PageItem>.z(id: String): Int = single { it.id == id }.zIndex

    private fun stackOf(vararg zIndexes: Pair<String, Int>) =
        zIndexes.map { (id, z) -> item(col = 0, row = 0, spanX = 2, spanY = 2, zIndex = z, id = id) }

    @Test
    fun `bring to front puts the item above every other`() {
        val items = stackOf("bottom" to 0, "middle" to 5, "top" to 9)

        val result = applyStacking("bottom", items, StackingAction.BRING_TO_FRONT)

        assertEquals(10, result.z("bottom"))
        assertEquals(listOf("middle", "top", "bottom"), paintOrder(result))
    }

    @Test
    fun `bring to front is a no-op for the item already on top`() {
        val items = stackOf("bottom" to 0, "top" to 9)

        assertSame(items, applyStacking("top", items, StackingAction.BRING_TO_FRONT))
    }

    @Test
    fun `bring to front still applies when the item merely ties for the highest zIndex`() {
        val items = stackOf("other" to 3, "tied" to 3)

        val result = applyStacking("tied", items, StackingAction.BRING_TO_FRONT)

        assertEquals(listOf("other", "tied"), paintOrder(result))
        assertTrue(result.z("tied") > result.z("other"))
    }

    @Test
    fun `send to back puts the item below every other`() {
        val items = stackOf("bottom" to 0, "middle" to 5, "top" to 9)

        val result = applyStacking("top", items, StackingAction.SEND_TO_BACK)

        assertEquals(-1, result.z("top"))
        assertEquals(listOf("top", "bottom", "middle"), paintOrder(result))
    }

    @Test
    fun `send to back is a no-op for the item already at the bottom`() {
        val items = stackOf("bottom" to 0, "top" to 9)

        assertSame(items, applyStacking("bottom", items, StackingAction.SEND_TO_BACK))
    }

    @Test
    fun `bring forward swaps with the next item up, leaving everything else alone`() {
        val items = stackOf("bottom" to 0, "middle" to 5, "top" to 9)

        val result = applyStacking("bottom", items, StackingAction.BRING_FORWARD)

        assertEquals(5, result.z("bottom"))
        assertEquals(0, result.z("middle"))
        assertEquals(9, result.z("top"))
        assertEquals(listOf("middle", "bottom", "top"), paintOrder(result))
    }

    @Test
    fun `send backward swaps with the next item down`() {
        val items = stackOf("bottom" to 0, "middle" to 5, "top" to 9)

        val result = applyStacking("top", items, StackingAction.SEND_BACKWARD)

        assertEquals(5, result.z("top"))
        assertEquals(9, result.z("middle"))
        assertEquals(listOf("bottom", "top", "middle"), paintOrder(result))
    }

    @Test
    fun `bring forward is a no-op at the top and send backward a no-op at the bottom`() {
        val items = stackOf("bottom" to 0, "top" to 9)

        assertSame(items, applyStacking("top", items, StackingAction.BRING_FORWARD))
        assertSame(items, applyStacking("bottom", items, StackingAction.SEND_BACKWARD))
    }

    /** Swapping two tied values would change nothing, so the Page is renumbered first. */
    @Test
    fun `bring forward still moves the item when it ties with its neighbour`() {
        val items = stackOf("first" to 4, "second" to 4)

        val result = applyStacking("first", items, StackingAction.BRING_FORWARD)

        assertEquals(listOf("second", "first"), paintOrder(result))
        assertTrue(result.z("first") > result.z("second"))
    }

    @Test
    fun `repeated bring forward walks the item up one position at a time`() {
        var items = stackOf("a" to 0, "b" to 1, "c" to 2)

        items = applyStacking("a", items, StackingAction.BRING_FORWARD)
        assertEquals(listOf("b", "a", "c"), paintOrder(items))
        items = applyStacking("a", items, StackingAction.BRING_FORWARD)
        assertEquals(listOf("b", "c", "a"), paintOrder(items))
        assertSame(items, applyStacking("a", items, StackingAction.BRING_FORWARD))
    }

    @Test
    fun `an item that is not on the page is left alone`() {
        val items = stackOf("onPage" to 0)

        assertSame(items, applyStacking("elsewhere", items, StackingAction.BRING_TO_FRONT))
    }

    @Test
    fun `stacking keeps the items in their stored order`() {
        val items = stackOf("a" to 0, "b" to 1, "c" to 2)

        val result = applyStacking("a", items, StackingAction.BRING_TO_FRONT)

        assertEquals(listOf("a", "b", "c"), result.map { it.id })
    }

    @Test
    fun `a single-item page has nothing to stack against`() {
        val items = stackOf("only" to 3)

        StackingAction.entries.forEach { action ->
            assertSame(items, applyStacking("only", items, action))
        }
    }
}
