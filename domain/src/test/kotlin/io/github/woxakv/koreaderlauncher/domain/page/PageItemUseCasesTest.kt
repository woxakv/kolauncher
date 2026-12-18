package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_EXTERNAL_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_GAP_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_SPACING_FOLLOWS_GLOBAL
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore

import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageItemUseCasesTest {

    private val grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48)
    private val pageId = PageLayout.FIRST_PAGE_ID

    private var nextId = 0
    private val repository = InMemoryPageLayoutRepository()
    private val ids = ItemIdGenerator { "id-${nextId++}" }
    private val addLauncherWidget = AddLauncherWidgetUseCase(repository, ids)
    private val addHostedWidget = AddHostedWidgetUseCase(repository, WidgetHost.None.asIdReleaser(), ids)
    private val moveItem = MoveItemUseCase(repository)
    private val resizeItem = ResizeItemUseCase(repository)
    private val removeItem = RemoveItemUseCase(repository, WidgetHost.None.asIdReleaser())
    private val restackItem = RestackItemUseCase(repository)
    private val updateWidget = UpdateLauncherWidgetUseCase(repository)
    private val settings = object : WidgetSettingsStore {
        val written = mutableListOf<Map<String, Any>>()
        override suspend fun read(widget: HostedWidget): Map<String, Any> = emptyMap()
        override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) { written += settings }
    }

    private val page get() = repository.state.value.pages.single { it.id == pageId }

    @Test
    fun `an item can be shown as a card and back, and nothing else about it changes`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = null)!!
        val before = page.items.single { it.id == id }
        val target = ItemTarget(PageTarget(pageId, grid), id)

        SetItemCardUseCase(repository)(target, card = true)
        assertEquals(before.copy(card = true), page.items.single { it.id == id })

        SetItemCardUseCase(repository)(target, card = false)
        assertEquals(before, page.items.single { it.id == id })
    }

    @Test
    fun `an item can have its own spacing and go back to following the global one`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = null)!!
        val before = page.items.single { it.id == id }
        val target = ItemTarget(PageTarget(pageId, grid), id)

        SetItemSpacingUseCase(repository, settings)(target, WidgetSpacing(externalDp = 0, gapDp = 12))
        assertEquals(before.copy(spacing = WidgetSpacing(0, 12)), page.items.single { it.id == id })

        SetItemSpacingUseCase(repository, settings)(target, WidgetSpacing())
        assertEquals(before, page.items.single { it.id == id })
        assertTrue("a Launcher widget has no settings to write", settings.written.isEmpty())
    }

    @Test
    fun `a hosted widget is handed its own spacing in its settings, and told to follow the global one again`() = runTest {
        val widget = HostedWidget(7, WidgetProvider("pkg", "Cls", 0L))
        val id = addHostedWidget(PageTarget(pageId, grid), widget, 100, 100)!!
        val target = ItemTarget(PageTarget(pageId, grid), id)

        SetItemSpacingUseCase(repository, settings)(target, WidgetSpacing(externalDp = 8, gapDp = null))
        SetItemSpacingUseCase(repository, settings)(target, WidgetSpacing())

        assertEquals(
            listOf(
                mapOf(WIDGET_EXTERNAL_KEY to 8, WIDGET_GAP_KEY to WIDGET_SPACING_FOLLOWS_GLOBAL),
                mapOf(WIDGET_EXTERNAL_KEY to WIDGET_SPACING_FOLLOWS_GLOBAL, WIDGET_GAP_KEY to WIDGET_SPACING_FOLLOWS_GLOBAL),
            ),
            settings.written,
        )
    }

    @Test
    fun `Pages the launcher creates are named in the language of that moment`() = runTest {
        val french = object : PageNames {
            override fun home() = "Accueil"
            override fun page(number: Int) = "Page n° $number"
            override fun preset(preset: PagePreset) = "Minimaliste"
        }

        val added = AddPageUseCase(repository, ids, french)()
        val preset = AddPagePresetUseCase(repository, ids, addLauncherWidget, names = french)(PagePreset.MINIMAL).pageId

        val names = repository.state.value.pages.associate { it.id to it.name }
        assertEquals("Page n° ${repository.state.value.pages.size - 1}", names[added])
        assertEquals("Minimaliste", names[preset])
        assertEquals("Accueil", PageLayout.firstLaunch(french.home()).pages.single().name)
    }

    @Test
    fun `the Minimal preset adds a new Page with a Clock and an App List and leaves other Pages alone`() = runTest {
        val before = repository.state.value.pages
        val preset = AddPagePresetUseCase(repository, ids, addLauncherWidget)

        val newId = preset(PagePreset.MINIMAL).pageId

        val pages = repository.state.value.pages
        assertEquals(before.size + 1, pages.size)
        assertEquals(before, pages.dropLast(1))
        val added = pages.single { it.id == newId }
        assertEquals("Minimal", added.name)
        assertTrue(added.items.any { it.widget is LauncherWidget.Clock })
        assertTrue(added.items.any { it.widget is LauncherWidget.AppList })
    }

    @Test
    fun `the Reading dashboard binds this app's widgets without asking and counts the ones it could not`() = runTest {
        val own = "io.github.woxakv.koreaderlauncher"
        fun info(name: String) = io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo(
            provider = WidgetProvider(own, "$own.app.widget.$name", 0),
            label = name,
            appLabel = "KoLauncher",
            minWidthDp = 100,
            minHeightDp = 100,
        )
        val host = object : WidgetHost {
            var nextId = 100
            val deleted = mutableListOf<Int>()
            override fun installedProviders() =
                listOf(info("CurrentlyReadingWidgetReceiver"), info("StatsWidgetReceiver"))
            override fun allocateId() = nextId++
            override fun deleteId(appWidgetId: Int) { deleted += appWidgetId }
            override fun allocatedIds() = emptySet<Int>()
            // Only the first widget binds without asking.
            override fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider) = appWidgetId == 100
            override fun isBound(appWidgetId: Int) = false
        }
        val adder = AddHostedWidgetUseCase(repository, host.asIdReleaser(), ids)
        val preset = AddPagePresetUseCase(repository, ids, addLauncherWidget, host, adder, own)

        val result = preset(PagePreset.READING_DASHBOARD)

        val added = repository.state.value.pages.single { it.id == result.pageId }
        assertEquals(1, added.items.size)
        // Stats did not bind, and the Bookshelf is not offered at all.
        assertEquals(2, result.skipped)
        assertEquals(listOf(101), host.deleted)
    }

    @Test
    fun `a new Clock lands at the preferred cell, two rows tall and as wide as the grid allows`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 3))

        val clock = page.items.single()
        assertEquals(id, clock.id)
        assertEquals(GridPosition(0, 3), GridPosition(clock.col, clock.row))
        assertEquals(8, clock.spanX)
        assertEquals(2, clock.spanY)
        assertEquals(LauncherWidget.Clock(), clock.widget)
    }

    @Test
    fun `a new Clock never lands on another item, and is drawn on top of everything`() = runTest {
        val first = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 0))
        val second = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 0))

        val (a, b) = page.items
        assertEquals(first, a.id)
        assertEquals(second, b.id)
        assertEquals(2, b.row)
        assertTrue(b.zIndex > a.zIndex)
    }

    @Test
    fun `an edit after a rotation leaves untouched items where they were, so rotating back restores them`() = runTest {
        val landscape = GridSpec(columns = 14, rows = 7, cellSizeDp = 48)
        val low = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 12))!!
        val other = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 0))!!

        updateWidget(PageTarget(pageId, landscape).item(other)) { LauncherWidget.Clock(HorizontalAlignment.CENTER) }

        val stored = page.items.single { it.id == low }
        assertEquals("row 12 does not fit 7 rows, but only the shown place is squeezed", 12, stored.row)
        assertEquals(8, stored.spanX)
        assertEquals(LauncherWidget.Clock(HorizontalAlignment.CENTER), page.items.single { it.id == other }.widget)
    }

    @Test
    fun `the layout remembers the grid it was edited on`() = runTest {
        addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())

        assertEquals(grid, repository.state.value.grid)
    }

    @Test
    fun `a move onto another item is allowed, a move off the grid is not`() = runTest {
        val under = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 0))!!
        val over = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 4))!!

        moveItem(PageTarget(pageId, grid).item(over), col = 0, row = 1)
        assertEquals(1, page.items.single { it.id == over }.row)

        moveItem(PageTarget(pageId, grid).item(over), col = 1, row = 1)
        assertEquals("8 wide at col 1 runs off an 8-column grid", 0, page.items.single { it.id == over }.col)
        assertEquals(0, page.items.single { it.id == under }.row)
    }

    @Test
    fun `a resize is clamped to the grid edge, never below one cell`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 12))!!

        resizeItem(PageTarget(pageId, grid).item(id), spanX = 3, spanY = 9)
        assertEquals(3, page.items.single().spanX)
        assertEquals(2, page.items.single().spanY)

        resizeItem(PageTarget(pageId, grid).item(id), spanX = 0, spanY = 1)
        assertEquals(1, page.items.single().spanX)
        assertEquals(1, page.items.single().spanY)
    }

    @Test
    fun `removing an item leaves the others`() = runTest {
        val gone = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())!!
        val kept = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())!!

        removeItem(PageTarget(pageId, grid).item(gone))

        assertEquals(listOf(kept), page.items.map { it.id })
    }

    @Test
    fun `restacking changes paint order`() = runTest {
        val bottom = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 0))!!
        val top = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 4))!!

        restackItem(PageTarget(pageId, grid).item(bottom), StackingAction.BRING_TO_FRONT)

        assertEquals(listOf(top, bottom), page.items.sortedBy { it.zIndex }.map { it.id })
    }

    @Test
    fun `a Clock's alignment and app can be changed`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())!!
        val app = AppId("org.example.clock", "org.example.clock.Main", 0L)

        updateWidget.update<LauncherWidget.Clock>(PageTarget(pageId, grid).item(id)) { it.copy(alignment = HorizontalAlignment.END, app = app) }

        assertEquals(LauncherWidget.Clock(HorizontalAlignment.END, app), page.items.single().widget)
    }

    @Test
    fun `an edit made on a different grid restates the layout for that grid first`() = runTest {
        val id = addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock(), at = GridPosition(0, 12))!!
        val landscape = GridSpec(columns = 14, rows = 7, cellSizeDp = 48)

        resizeItem(PageTarget(pageId, landscape).item(id), spanX = 4, spanY = 2)

        val clock = page.items.single()
        assertEquals(5, clock.row)
        assertEquals(4, clock.spanX)
        assertEquals(landscape, repository.state.value.grid)
    }

    @Test
    fun `with no grid measured yet, adding falls back to the last known grid`() = runTest {
        addLauncherWidget(PageTarget(pageId, grid), LauncherWidget.Clock())
        addLauncherWidget(PageTarget(pageId, null), LauncherWidget.Clock())

        assertEquals(2, page.items.size)
        assertEquals(2, page.items[1].row)
    }

    @Test
    fun `there is nowhere to add on a full page`() = runTest {
        val tiny = GridSpec(columns = 2, rows = 2, cellSizeDp = 48)
        addLauncherWidget(PageTarget(pageId, tiny), LauncherWidget.Clock())

        assertNull(addLauncherWidget(PageTarget(pageId, tiny), LauncherWidget.Clock()))
        assertEquals(1, page.items.size)
    }
}
