package io.github.woxakv.koreaderlauncher.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavBarSettingsTest {

    @Test
    fun `the default order is Home, Library, Stats, Vocabulary, Settings`() {
        assertEquals(
            listOf(NavTab.HOME, NavTab.LIBRARY, NavTab.STATS, NavTab.VOCABULARY, NavTab.SETTINGS),
            NavBarSettings().order,
        )
    }

    @Test
    fun `moving a tab keeps every tab and stays inside the bar`() {
        val moved = NavBarSettings().moved(NavTab.SETTINGS, -2)
        assertEquals(listOf(NavTab.HOME, NavTab.LIBRARY, NavTab.SETTINGS, NavTab.STATS, NavTab.VOCABULARY), moved.order)
        assertEquals(NavBarSettings(), NavBarSettings().moved(NavTab.HOME, -1))
        assertEquals(NavTab.HOME, NavBarSettings().moved(NavTab.HOME, 99).order.last())
    }

    @Test
    fun `a typed name replaces the tab name and a blank one restores it`() {
        val named = NavBarSettings().renamed(NavTab.STATS, "  Numbers ")
        assertEquals("Numbers", named.customName(NavTab.STATS))
        assertNull(named.renamed(NavTab.STATS, "  ").customName(NavTab.STATS))
    }

    @Test
    fun `a stored order missing a tab gets it back at the end`() {
        assertEquals(
            listOf(NavTab.STATS, NavTab.HOME, NavTab.LIBRARY, NavTab.VOCABULARY, NavTab.SETTINGS),
            NavBarSettings.normalisedOrder(listOf(NavTab.STATS, NavTab.HOME, NavTab.STATS)),
        )
    }

    @Test
    fun `Library, Stats and Vocabulary can be hidden one by one, Home and Settings cannot`() {
        val settings = NavBarSettings().withShown(NavTab.STATS, false).withShown(NavTab.HOME, false).withShown(NavTab.SETTINGS, false)
        assertEquals(false, settings.isShown(NavTab.STATS))
        assertEquals(true, settings.isShown(NavTab.LIBRARY))
        assertEquals(true, settings.isShown(NavTab.HOME))
        assertEquals(true, settings.isShown(NavTab.SETTINGS))
        assertEquals(true, settings.withShown(NavTab.STATS, true).isShown(NavTab.STATS))
    }
}
