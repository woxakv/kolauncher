package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Test

class PageSpacingTest {
    private val global = PageSpacing(externalHorizontalDp = 16, externalVerticalDp = 8, gapDp = 4)

    @Test
    fun `a widget that sets nothing draws with the global spacing`() {
        assertEquals(global, global.resolvedFor(WidgetSpacing()))
    }

    @Test
    fun `its own External replaces the global one on all four sides`() {
        assertEquals(PageSpacing(12, 12, 4), global.resolvedFor(WidgetSpacing(externalDp = 12)))
    }

    @Test
    fun `its own Gap replaces the global one and leaves External alone`() {
        assertEquals(PageSpacing(16, 8, 0), global.resolvedFor(WidgetSpacing(gapDp = 0)))
    }

    @Test
    fun `stepping External spacing sets all four sides, and Gap is its own value`() {
        val stepped = PageSpacing(externalHorizontalDp = 16, externalVerticalDp = 0, gapDp = 8).withExternal(20)

        assertEquals(PageSpacing(20, 20, 8), stepped)
        assertEquals(PageSpacing(20, 20, 12), stepped.withGap(12))
    }

    @Test
    fun `values are kept within 0 to 48 dp`() {
        assertEquals(48, PageSpacing().withExternal(99).externalHorizontalDp)
        assertEquals(0, PageSpacing().withGap(-5).gapDp)
    }

    @Test
    fun `a widget's spacing is kept within 0 to 48 dp`() {
        assertEquals(WidgetSpacing(48, 0), WidgetSpacing.of(external = 99, gap = -3))
        assertEquals(WidgetSpacing(null, null), WidgetSpacing.of(external = null, gap = null))
    }
}
