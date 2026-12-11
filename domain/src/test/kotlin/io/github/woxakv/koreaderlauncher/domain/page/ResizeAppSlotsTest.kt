package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from an earlier launcher's slot-resize tests, for an immutable App List: resizing returns a copy. */
class ResizeAppSlotsTest {

    private fun appList(vararg slots: AppSlot) = LauncherWidget.AppList(slots = slots.toList())

    private fun filled(name: String) = AppSlot(app = AppId("pkg.$name", "$name.Main", 0L))

    private val LauncherWidget.AppList.packages get() = slots.map { it.app?.packageName }

    @Test
    fun `growing appends empty slots and leaves the existing ones alone`() {
        val list = appList(filled("a"), filled("b")).resizeAppSlots(5)

        assertEquals(listOf("pkg.a", "pkg.b", null, null, null), list.packages)
        for (i in 2 until 5) assertNull(list.slots[i].customLabel)
    }

    @Test
    fun `shrinking drops trailing slots even when they hold apps`() {
        val list = appList(filled("a"), filled("b"), filled("c"), filled("d")).resizeAppSlots(2)

        assertEquals(listOf("pkg.a", "pkg.b"), list.packages)
    }

    @Test
    fun `an already-correct count returns the same list unchanged`() {
        val list = appList(filled("a"), AppSlot(), filled("c"))

        // Same instance, not just an equal one: a no-op must not churn what the Page exposes.
        assertSame(list, list.resizeAppSlots(3))
    }

    @Test
    fun `resizing leaves the original list untouched`() {
        val original = appList(filled("a"))

        original.resizeAppSlots(3)

        assertEquals(listOf("pkg.a"), original.packages)
    }

    @Test
    fun `a count outside the supported range is clamped, never applied raw`() {
        val tooFew = appList(filled("a"), filled("b")).resizeAppSlots(0)
        assertEquals(MIN_APP_LIST_SLOT_COUNT, tooFew.slots.size)
        // Never empty: a zero-slot list would render as nothing the user could get back.
        assertTrue(tooFew.slots.isNotEmpty())

        val tooMany = appList(filled("a")).resizeAppSlots(MAX_APP_LIST_SLOT_COUNT + 4)
        assertEquals(MAX_APP_LIST_SLOT_COUNT, tooMany.slots.size)
    }

    @Test
    fun `the stepper's range is one to eight, and a new list starts inside it`() {
        assertEquals(1, MIN_APP_LIST_SLOT_COUNT)
        assertEquals(8, MAX_APP_LIST_SLOT_COUNT)
        assertEquals(DEFAULT_APP_LIST_SLOT_COUNT, LauncherWidget.AppList().slots.size)
        assertTrue(DEFAULT_APP_LIST_SLOT_COUNT in MIN_APP_LIST_SLOT_COUNT..MAX_APP_LIST_SLOT_COUNT)
    }
}
