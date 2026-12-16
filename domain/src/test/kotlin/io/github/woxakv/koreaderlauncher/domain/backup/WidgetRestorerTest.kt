package io.github.woxakv.koreaderlauncher.domain.backup

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRestorerTest {

    private val clock = WidgetProvider("org.example", "org.example.Clock", 0L)
    private val music = WidgetProvider("org.example", "org.example.Music", 0L)
    private val gone = WidgetProvider("org.gone", "org.gone.Widget", 0L)

    private val host = FakeHost(installed = listOf(clock, music))
    private val pages = FakePages(PageLayout(listOf(Page("home", "Home"))))
    private val written = mutableListOf<Pair<HostedWidget, Map<String, Any>>>()
    private val settings = object : WidgetSettingsStore {
        override suspend fun read(widget: HostedWidget) = emptyMap<String, Any>()
        override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) {
            written += widget to settings
        }
    }
    private val restorer = WidgetRestorer(host, pages, settings)

    private fun widget(label: String, provider: WidgetProvider, values: Map<String, Any> = emptyMap()) =
        BackupWidget(label, "home", PageItem(label, 1, 2, 3, 4, 5, HostedWidget(0, provider), card = true), values)

    private val placed get() = pages.state.value.pages.single().items

    @Test
    fun `widgets the app may bind go back where they were, with their settings`() = runTest {
        host.alwaysAllowed = true

        val step = restorer.start(listOf(widget("Clock", clock, mapOf("rows" to 2)), widget("Music", music)))

        assertEquals(WidgetRestoreStep.Finished(missing = emptyList()), step)
        assertEquals(
            listOf(
                PageItem("Clock", 1, 2, 3, 4, 5, HostedWidget(1, clock), card = true),
                PageItem("Music", 1, 2, 3, 4, 5, HostedWidget(2, music), card = true),
            ),
            placed,
        )
        assertEquals(listOf(HostedWidget(1, clock) to mapOf<String, Any>("rows" to 2)), written)
    }

    @Test
    fun `a widget whose app is gone is left out and named`() = runTest {
        host.alwaysAllowed = true

        val step = restorer.start(listOf(widget("Gone", gone), widget("Clock", clock)))

        assertEquals(WidgetRestoreStep.Finished(missing = listOf("Gone")), step)
        assertEquals(listOf("Clock"), placed.map { it.id })
    }

    @Test
    fun `the user is asked for permission, and the widget is placed once given`() = runTest {
        val step = restorer.start(listOf(widget("Clock", clock)))
        assertEquals(WidgetRestoreStep.AskPermission(1, clock), step)

        host.bound += 1
        assertEquals(WidgetRestoreStep.Finished(emptyList()), restorer.onPermissionResult())
        assertEquals(listOf("Clock"), placed.map { it.id })
    }

    @Test
    fun `after a refusal the user is not asked again and the ids are freed`() = runTest {
        restorer.start(listOf(widget("Clock", clock), widget("Music", music)))

        val step = restorer.onPermissionResult()

        assertEquals(WidgetRestoreStep.Finished(missing = listOf("Clock", "Music")), step)
        assertTrue(placed.isEmpty())
        assertTrue(host.allocated.isEmpty())
    }

    private class FakeHost(private val installed: List<WidgetProvider>) : WidgetHost {
        var alwaysAllowed = false
        val bound = mutableSetOf<Int>()
        val allocated = mutableSetOf<Int>()
        private var nextId = 1

        override fun installedProviders() = installed.map { WidgetProviderInfo(it, it.className, it.packageName, 40, 40) }
        override fun allocateId() = nextId++.also { allocated += it }
        override fun deleteId(appWidgetId: Int) { allocated -= appWidgetId }
        override fun allocatedIds(): Set<Int> = allocated
        override fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider) =
            alwaysAllowed.also { if (it) bound += appWidgetId }
        override fun isBound(appWidgetId: Int) = appWidgetId in bound
    }

    private class FakePages(initial: PageLayout) : PageLayoutRepository {
        val state = MutableStateFlow(initial)
        override val layout = state
        override suspend fun update(transform: (PageLayout) -> PageLayout) { state.value = transform(state.value) }
    }
}
