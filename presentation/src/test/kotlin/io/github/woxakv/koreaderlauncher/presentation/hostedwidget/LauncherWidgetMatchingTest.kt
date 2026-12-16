package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import io.github.woxakv.koreaderlauncher.presentation.page.LauncherWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherWidgetMatchingTest {
    private val all = LauncherWidgetKind.entries

    @Test
    fun `a blank search lists every Launcher widget`() {
        assertEquals(all, all.matching("  ", ::name))
    }

    @Test
    fun `a search keeps the Launcher widgets whose name contains it, ignoring case`() {
        assertEquals(listOf(LauncherWidgetKind.CLOCK), all.matching("clo", ::name))
        assertEquals(emptyList<LauncherWidgetKind>(), all.matching("zzz", ::name))
    }

    private fun name(kind: LauncherWidgetKind) = if (kind == LauncherWidgetKind.CLOCK) "Clock" else "App List"
}
