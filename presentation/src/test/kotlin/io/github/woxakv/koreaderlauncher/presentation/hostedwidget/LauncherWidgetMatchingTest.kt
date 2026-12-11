package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import io.github.woxakv.koreaderlauncher.presentation.page.LauncherWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherWidgetMatchingTest {
    private val all = LauncherWidgetKind.entries

    @Test
    fun `a blank search lists every Launcher widget`() {
        assertEquals(all, all.matching("  "))
    }

    @Test
    fun `a search keeps the Launcher widgets whose name contains it, ignoring case`() {
        assertEquals(listOf(LauncherWidgetKind.CLOCK), all.matching("clo"))
        assertEquals(emptyList<LauncherWidgetKind>(), all.matching("zzz"))
    }
}
