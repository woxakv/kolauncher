package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.PageWidget
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileHostedWidgetsUseCaseTest {

    private val provider = WidgetProvider("com.example", "com.example.Widget", 0)
    private val host = FakeWidgetHost()

    private fun item(id: String, widget: PageWidget) = PageItem(id, 0, 0, 1, 1, widget = widget)

    private fun repository(vararg pages: Page) = object : PageLayoutRepository {
        override val layout = MutableStateFlow(PageLayout(pages.toList()))
        override suspend fun update(transform: (PageLayout) -> PageLayout) = layout.update(transform)
    }

    @Test
    fun `ids held by the host but on no Page are freed, on every Page`() = runTest {
        val onFirst = host.allocateId()
        val onSecond = host.allocateId()
        val leaked = host.allocateId()
        val repository = repository(
            Page("a", "A", listOf(item("1", HostedWidget(onFirst, provider)), item("2", LauncherWidget.Clock()))),
            Page("b", "B", listOf(item("3", HostedWidget(onSecond, provider)))),
        )

        val freed = ReconcileHostedWidgetsUseCase(repository, host)()

        assertEquals(setOf(leaked), freed)
        assertEquals(setOf(onFirst, onSecond), host.allocatedIds())
    }
}
