package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo

/** A widget host that keeps its ids in memory and binds without asking when [bindAllowed]. */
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

    val configurableIds = mutableSetOf<Int>()
    override fun canConfigure(appWidgetId: Int): Boolean = appWidgetId in configurableIds

    /** What the system's bind-permission screen does when the user allows it. */
    fun userAllowsBind(appWidgetId: Int, provider: WidgetProvider) {
        bound[appWidgetId] = provider
    }
}

fun widgetInfo(
    appLabel: String,
    label: String,
    packageName: String = "pkg.${appLabel.lowercase()}",
    minWidthDp: Int = 110,
    minHeightDp: Int = 40,
    needsConfiguration: Boolean = false,
    userSerial: Long = 0,
) = WidgetProviderInfo(
    provider = WidgetProvider(packageName, "$packageName.${label.replace(" ", "")}", userSerial),
    label = label,
    appLabel = appLabel,
    minWidthDp = minWidthDp,
    minHeightDp = minHeightDp,
    needsConfiguration = needsConfiguration,
)
