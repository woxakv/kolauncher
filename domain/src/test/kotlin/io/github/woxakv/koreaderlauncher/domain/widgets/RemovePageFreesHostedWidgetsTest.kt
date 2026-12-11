package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.RemovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemovePageFreesHostedWidgetsTest {

    private val provider = WidgetProvider("com.example", "com.example.Widget", 0)
    private val host = FakeWidgetHost()

    @Test
    fun `removing a Page frees the widget ids of the Hosted widgets on it, and only those`() = runTest {
        val onRemoved = host.allocateId()
        val onKept = host.allocateId()
        val repository = object : PageLayoutRepository {
            override val layout = MutableStateFlow(
                PageLayout(
                    listOf(
                        Page("a", "A", listOf(PageItem("1", 0, 0, 1, 1, widget = HostedWidget(onKept, provider)))),
                        Page(
                            "b",
                            "B",
                            listOf(
                                PageItem("2", 0, 0, 1, 1, widget = HostedWidget(onRemoved, provider)),
                                PageItem("3", 0, 0, 1, 1, widget = LauncherWidget.Clock()),
                            ),
                        ),
                    ),
                ),
            )
            override suspend fun update(transform: (PageLayout) -> PageLayout) = layout.update(transform)
        }
        val removePage = RemovePageUseCase(repository, host.asIdReleaser())

        assertTrue(removePage("b"))

        assertEquals(setOf(onKept), host.allocatedIds())
    }
}
