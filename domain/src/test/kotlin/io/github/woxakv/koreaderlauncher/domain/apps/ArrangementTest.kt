package io.github.woxakv.koreaderlauncher.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrangementTest {

    @Test
    fun `a plain List is today's look`() {
        val plain = Arrangement()

        assertEquals(ArrangementKind.LIST, plain.kind)
        assertEquals(IconPosition.OFF, plain.icons)
        assertFalse(plain.showsIcon)
        assertTrue(plain.showsLabel)
        assertEquals(IconSize.MEDIUM, plain.iconSize)
    }

    @Test
    fun `icons only and a Grid default to large icons, other Lists to medium`() {
        assertEquals(IconSize.LARGE, Arrangement(icons = IconPosition.ONLY).iconSize)
        assertEquals(IconSize.LARGE, Arrangement(kind = ArrangementKind.GRID).iconSize)
        assertEquals(IconSize.MEDIUM, Arrangement(icons = IconPosition.LEFT).iconSize)
        assertEquals(IconSize.MEDIUM, Arrangement(icons = IconPosition.RIGHT).iconSize)
    }

    @Test
    fun `a chosen icon size wins over the default`() {
        assertEquals(IconSize.SMALL, Arrangement(kind = ArrangementKind.GRID, size = IconSize.SMALL).iconSize)
        assertEquals(IconSize.EXTRA_LARGE, Arrangement(size = IconSize.EXTRA_LARGE).iconSize)
    }

    @Test
    fun `a List shows a label unless it is icons only, and an icon unless they are off`() {
        assertTrue(Arrangement(icons = IconPosition.LEFT).showsLabel)
        assertTrue(Arrangement(icons = IconPosition.LEFT).showsIcon)
        assertFalse(Arrangement(icons = IconPosition.ONLY).showsLabel)
        assertTrue(Arrangement(icons = IconPosition.ONLY).showsIcon)
    }

    @Test
    fun `a Grid always shows icons, with the label under them or not`() {
        val labelled = Arrangement(kind = ArrangementKind.GRID, gridLabels = true)
        val iconsOnly = Arrangement(kind = ArrangementKind.GRID, gridLabels = false)

        assertTrue(labelled.showsIcon && labelled.showsLabel)
        assertTrue(iconsOnly.showsIcon)
        assertFalse(iconsOnly.showsLabel)
    }

    @Test
    fun `columns stay between 2 and 6`() {
        assertEquals(4, Arrangement().columns)
        assertEquals(2, Arrangement.coerceColumns(0))
        assertEquals(2, Arrangement.coerceColumns(-3))
        assertEquals(6, Arrangement.coerceColumns(12))
        assertEquals(5, Arrangement.coerceColumns(5))
        assertEquals(6, Arrangement().withColumns(9).columns)
    }
}
