package io.github.woxakv.koreaderlauncher.domain.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageListTest {

    private val home = Page(id = "home", name = "Home")
    private val reading = Page(id = "reading", name = "Reading")
    private val tools = Page(id = "tools", name = "Tools")
    private val three = PageLayout(pages = listOf(home, reading, tools))

    private fun PageLayout.ids() = pages.map { it.id }

    @Test
    fun `the current Page is the first Page until one is chosen`() {
        assertEquals("home", three.currentPage.id)
    }

    @Test
    fun `the current Page is remembered by id, so it survives a reorder`() {
        val layout = three.withCurrentPage("tools").movePage("tools", toIndex = 0)

        assertEquals("tools", layout.currentPage.id)
    }

    @Test
    fun `a current Page id that no longer exists falls back to the first Page`() {
        assertEquals("home", three.copy(currentPageId = "gone").currentPage.id)
    }

    @Test
    fun `choosing a Page that does not exist changes nothing`() {
        assertEquals(three, three.withCurrentPage("gone"))
    }

    @Test
    fun `a new Page is added empty at the end`() {
        val layout = three.addPage(id = "new", name = "Page 4")

        assertEquals(listOf("home", "reading", "tools", "new"), layout.ids())
        assertEquals(Page(id = "new", name = "Page 4"), layout.pages.last())
    }

    @Test
    fun `removing a Page drops it and its widgets`() {
        val withItems = three.copy(pages = listOf(home, reading.copy(items = listOf(item(0, 0))), tools))

        val removal = withItems.removePage("reading")!!

        assertEquals(listOf("home", "tools"), removal.layout.ids())
        assertEquals(emptyList<Int>(), removal.freedHostedWidgetIds)
    }

    @Test
    fun `the last Page cannot be removed`() {
        assertNull(PageLayout(pages = listOf(home)).removePage("home"))
    }

    @Test
    fun `removing an unknown Page is refused`() {
        assertNull(three.removePage("gone"))
    }

    @Test
    fun `removing the current Page makes the one before it current`() {
        val removal = three.withCurrentPage("tools").removePage("tools")!!

        assertEquals("reading", removal.layout.currentPage.id)
    }

    @Test
    fun `removing the current first Page makes the next one current`() {
        val removal = three.withCurrentPage("home").removePage("home")!!

        assertEquals("reading", removal.layout.currentPage.id)
    }

    @Test
    fun `removing another Page keeps the current Page`() {
        val removal = three.withCurrentPage("tools").removePage("home")!!

        assertEquals("tools", removal.layout.currentPage.id)
    }

    @Test
    fun `a Page can be renamed, and a blank name is refused`() {
        assertEquals("Books", three.renamePage("reading", "  Books ").pages[1].name)
        assertEquals(three, three.renamePage("reading", "   "))
    }

    @Test
    fun `a Page moves to a new place, clamped to the ends of the list`() {
        assertEquals(listOf("reading", "home", "tools"), three.movePage("reading", toIndex = 0).ids())
        assertEquals(listOf("home", "tools", "reading"), three.movePage("reading", toIndex = 5).ids())
        assertEquals(listOf("reading", "home", "tools"), three.movePage("reading", toIndex = -1).ids())
        assertEquals(listOf("reading", "tools", "home"), three.movePage("home", toIndex = 2).ids())
    }

    @Test
    fun `turning to the next Page from the current one`() {
        assertEquals(PageTurn.ToPage("reading"), three.turnPage(PageStep.NEXT))
        assertEquals(PageTurn.ToPage("home"), three.withCurrentPage("reading").turnPage(PageStep.PREVIOUS))
    }

    @Test
    fun `turning past either end reports which end, for an edge action to handle`() {
        assertEquals(PageTurn.PastFirst, three.turnPage(PageStep.PREVIOUS))
        assertEquals(PageTurn.PastLast, three.withCurrentPage("tools").turnPage(PageStep.NEXT))
    }
}
