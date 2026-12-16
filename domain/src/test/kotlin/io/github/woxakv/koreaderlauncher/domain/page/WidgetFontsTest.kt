package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetFontsTest {

    private fun item(id: String, widget: LauncherWidget) = PageItem(id, 0, 0, 4, 2, 0, widget)

    @Test
    fun `the Launcher widgets using a font are listed with their Page`() {
        val font = FontRef.Added("a")
        val layout = PageLayout(
            listOf(
                Page("home", "Home", listOf(item("1", LauncherWidget.Clock(dateFont = font)), item("2", LauncherWidget.AppList()))),
                Page("two", "Apps", listOf(item("3", LauncherWidget.AppList(font = font)))),
            ),
        )

        val used = layout.launcherWidgetsUsing("a").map { (widget, page) -> widget to page.name }

        assertEquals(listOf(LauncherWidget.Clock(dateFont = font) to "Home", LauncherWidget.AppList(font = font) to "Apps"), used)
    }
}
