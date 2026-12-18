package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.page.AppSlot
import io.github.woxakv.koreaderlauncher.domain.page.ListDirection
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageNames
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class PageLayoutLocalDataSourceTest {

    private val dataStore: DataStore<Preferences> = File.createTempFile("page_layout_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }

    private val dataSource = PageLayoutLocalDataSource(dataStore, PageNames.English)

    private fun clock(id: String, alignment: HorizontalAlignment = HorizontalAlignment.START, app: AppId? = null) =
        PageItem(id = id, col = 1, row = 2, spanX = 3, spanY = 2, zIndex = 4, widget = LauncherWidget.Clock(alignment, app))

    @Test
    fun `the current Page is remembered across restarts`() = runTest {
        val layout = PageLayout(
            pages = listOf(Page(id = "home", name = "Home"), Page(id = "second", name = "Second")),
            currentPageId = "second",
        )

        dataSource.update { layout }

        assertEquals("second", PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first().currentPage.id)
    }

    @Test
    fun `a fresh install has one Page with a Clock at the top and an App List under it`() = runTest {
        val page = dataSource.layout.first().pages.single()

        val (clock, appList) = page.items
        assertEquals(LauncherWidget.Clock(), clock.widget)
        assertEquals(0, clock.row)
        assertEquals(LauncherWidget.AppList(), appList.widget)
        assertEquals(clock.row + clock.spanY, appList.row)
        assertEquals(clock.spanX, appList.spanX)
    }

    @Test
    fun `an App List keeps its icon setting`() = runTest {
        val list = PageItem(id = "list", col = 0, row = 0, spanX = 4, spanY = 4, widget = LauncherWidget.AppList(arrangement = Arrangement(icons = IconPosition.RIGHT)))

        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(list)))) }

        assertEquals(list, dataSource.layout.first().pages.single().items.single())
    }

    @Test
    fun `an App List keeps a Grid with its label, columns and icon size`() = runTest {
        val grid = Arrangement(kind = ArrangementKind.GRID, gridLabels = false, columns = 3, size = IconSize.SMALL)
        val list = PageItem(id = "list", col = 0, row = 0, spanX = 4, spanY = 4, widget = LauncherWidget.AppList(arrangement = grid))

        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(list)))) }

        assertEquals(list, PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first().pages.single().items.single())
    }

    @Test
    fun `an App List saved before Arrangements reads back as a List with its icon setting`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"l","col":0,"row":0,"spanX":4,"spanY":4,"widget":{"type":"app_list","icons":"RIGHT"}}
                ]}]}
            """.trimIndent()
        }

        val widget = dataSource.layout.first().pages.single().items.single().widget as LauncherWidget.AppList

        assertEquals(Arrangement(icons = IconPosition.RIGHT), widget.arrangement)
    }

    @Test
    fun `stored columns outside the range are brought back into it`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"l","col":0,"row":0,"spanX":4,"spanY":4,"widget":{"type":"app_list","arrangement":"GRID","columns":40}}
                ]}]}
            """.trimIndent()
        }

        val widget = dataSource.layout.first().pages.single().items.single().widget as LauncherWidget.AppList

        assertEquals(ArrangementKind.GRID, widget.arrangement.kind)
        assertEquals(6, widget.arrangement.columns)
    }

    @Test
    fun `Clock and App List keep their Advanced Appearance`() = runTest {
        val items = listOf(
            PageItem(
                id = "clock", col = 0, row = 0, spanX = 4, spanY = 2,
                widget = LauncherWidget.Clock(timeFont = FontRef.Added("a"), dateFont = FontRef.System, timeScale = 60, dateScale = 90),
            ),
            PageItem(id = "list", col = 0, row = 2, spanX = 4, spanY = 4, widget = LauncherWidget.AppList(font = FontRef.Added("b"), textSize = 30)),
        )

        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = items))) }

        assertEquals(items, dataSource.layout.first().pages.single().items)
    }

    @Test
    fun `an item keeps its own spacing, and one without any follows the global spacing`() = runTest {
        val own = PageItem(
            id = "own", col = 0, row = 0, spanX = 4, spanY = 2, widget = LauncherWidget.Clock(),
            spacing = WidgetSpacing(externalDp = 0, gapDp = 12),
        )
        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(own)))) }

        assertEquals(own, dataSource.layout.first().pages.single().items.single())
        assertEquals(WidgetSpacing(null, null), PageItem(id = "x", col = 0, row = 0, spanX = 1, spanY = 1, widget = LauncherWidget.Clock()).spacing)
    }

    @Test
    fun `an item keeps its card look, and an older item without it is plain`() = runTest {
        val card = PageItem(id = "card", col = 0, row = 0, spanX = 4, spanY = 2, widget = LauncherWidget.Clock(), card = true)

        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(card)))) }

        assertEquals(card, dataSource.layout.first().pages.single().items.single())
        assertEquals(false, PageItem(id = "x", col = 0, row = 0, spanX = 1, spanY = 1, widget = LauncherWidget.Clock()).card)
    }

    @Test
    fun `a layout survives a round trip`() = runTest {
        val layout = PageLayout(
            pages = listOf(
                Page(
                    id = "home",
                    name = "Home",
                    items = listOf(
                        clock("a"),
                        clock("b", HorizontalAlignment.END, AppId("org.example.clock", "org.example.clock.Main", 0L)),
                    ),
                ),
                Page(id = "second", name = "Second"),
            ),
            grid = GridSpec(columns = 8, rows = 14, cellSizeDp = 48),
        )

        dataSource.update { layout }

        assertEquals(layout, dataSource.layout.first())
        assertEquals(layout, PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first())
    }

    @Test
    fun `a stored Date & Screen Time item reads back as a Clock with the date on, in the same cell and size`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"d","col":1,"row":2,"spanX":4,"spanY":3,"zIndex":5,"widget":{"type":"date_screen_time","alignment":"CENTER","showScreenTime":true,
                    "calendarApp":{"packageName":"org.example.calendar","activityName":"org.example.calendar.Main","userSerial":0},
                    "screenTimeApp":{"packageName":"org.example.wellbeing","activityName":"org.example.wellbeing.Main","userSerial":10}}},
                  {"id":"e","col":0,"row":6,"spanX":2,"spanY":2,"widget":{"type":"date_screen_time","showScreenTime":false}}
                ]}]}
            """.trimIndent()
        }

        val items = dataSource.layout.first().pages.single().items

        assertEquals(
            listOf(
                PageItem(
                    id = "d", col = 1, row = 2, spanX = 4, spanY = 3, zIndex = 5,
                    widget = LauncherWidget.Clock(
                        alignment = HorizontalAlignment.CENTER,
                        app = AppId("org.example.calendar", "org.example.calendar.Main", 0L),
                        showDate = true,
                    ),
                ),
                PageItem(
                    id = "e", col = 0, row = 6, spanX = 2, spanY = 2,
                    widget = LauncherWidget.Clock(HorizontalAlignment.START, app = null, showDate = true),
                ),
            ),
            items,
        )
    }

    @Test
    fun `a converted Date & Screen Time item is saved as a Clock`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"d","col":0,"row":0,"spanX":4,"spanY":2,"widget":{"type":"date_screen_time"}}
                ]}]}
            """.trimIndent()
        }

        dataSource.update { it }

        val stored = dataStore.data.first()[stringPreferencesKey("page_layout")]!!
        assertEquals(false, stored.contains("date_screen_time"))
        assertEquals(LauncherWidget.Clock(showDate = true), PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first().pages.single().items.single().widget)
    }

    @Test
    fun `a Clock's show-date option is saved, and a Clock stored without it keeps it off`() = runTest {
        val withDate = PageItem(id = "d", col = 0, row = 0, spanX = 4, spanY = 2, widget = LauncherWidget.Clock(showDate = true))
        dataSource.update { PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(withDate)))) }
        assertEquals(withDate, PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first().pages.single().items.single())

        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"c","col":0,"row":0,"spanX":2,"spanY":2,"zIndex":1,"widget":{"type":"clock","alignment":"CENTER"}}
                ]}]}
            """.trimIndent()
        }
        assertEquals(LauncherWidget.Clock(HorizontalAlignment.CENTER, showDate = false), dataSource.layout.first().pages.single().items.single().widget)
    }

    @Test
    fun `an item of a widget type this version doesn't know is dropped, the rest are kept`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("page_layout")] = """
                {"pages":[{"id":"home","name":"Home","items":[
                  {"id":"x","col":0,"row":0,"spanX":1,"spanY":1,"zIndex":0,"widget":{"type":"from_the_future"}},
                  {"id":"c","col":0,"row":0,"spanX":2,"spanY":2,"zIndex":1,"widget":{"type":"clock","alignment":"CENTER"}}
                ]}]}
            """.trimIndent()
        }

        val items = dataSource.layout.first().pages.single().items

        assertEquals(listOf("c"), items.map { it.id })
        assertEquals(LauncherWidget.Clock(HorizontalAlignment.CENTER), items.single().widget)
    }

    @Test
    fun `an App List survives a round trip with its slots, direction and alignment`() = runTest {
        val reader = AppId("org.example.reader", "org.example.reader.Main", 10L)
        val appList = PageItem(
            id = "list",
            col = 0,
            row = 3,
            spanX = 3,
            spanY = 2,
            widget = LauncherWidget.AppList(
                slots = listOf(AppSlot(reader, customLabel = "Books"), AppSlot(), AppSlot(reader)),
                direction = ListDirection.HORIZONTAL,
                alignment = HorizontalAlignment.END,
            ),
        )
        val layout = PageLayout(pages = listOf(Page(id = "home", name = "Home", items = listOf(appList))))

        dataSource.update { layout }

        assertEquals(layout, PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first())
    }

    @Test
    fun `an unreadable layout falls back to one empty Page`() = runTest {
        dataStore.edit { it[stringPreferencesKey("page_layout")] = "not json" }

        assertEquals(PageLayout.initial(), dataSource.layout.first())
    }
}
