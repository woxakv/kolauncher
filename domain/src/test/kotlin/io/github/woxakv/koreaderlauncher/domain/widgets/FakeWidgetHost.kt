package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider

/** A widget host that keeps its ids in memory and binds when [bindAllowed]. */
class FakeWidgetHost(
    var providers: List<WidgetProviderInfo> = emptyList(),
    var bindAllowed: Boolean = true,
) : WidgetHost {
    private var nextId = 100
    private val allocated = mutableSetOf<Int>()
    private val bound = mutableMapOf<Int, WidgetProvider>()

    override fun installedProviders(): List<WidgetProviderInfo> = providers
    override fun allocateId(): Int = nextId++.also { allocated += it }
    override fun deleteId(appWidgetId: Int) {
        allocated -= appWidgetId
        bound -= appWidgetId
    }
    override fun allocatedIds(): Set<Int> = allocated.toSet()
    override fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider): Boolean {
        if (bindAllowed) bound[appWidgetId] = provider
        return bindAllowed
    }
    override fun isBound(appWidgetId: Int): Boolean = appWidgetId in bound
}
