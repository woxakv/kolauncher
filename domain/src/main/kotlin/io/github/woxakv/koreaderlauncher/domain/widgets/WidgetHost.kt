package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider

/**
 * This launcher's widget host: the widget ids it holds and the providers it can bind them to.
 * Hosted widgets on Pages are the only owners of these ids.
 */
interface WidgetHost {
    /** Every widget provider the user can add, in all of the user's profiles. */
    fun installedProviders(): List<WidgetProviderInfo>

    fun allocateId(): Int

    /** Gives [appWidgetId] back to the system. */
    fun deleteId(appWidgetId: Int)

    /** Every id this host currently holds. */
    fun allocatedIds(): Set<Int>

    /**
     * Binds [appWidgetId] to [provider] if this app may do so without asking. False means the
     * user has to be asked through the system's bind-permission screen.
     */
    fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider): Boolean

    fun isBound(appWidgetId: Int): Boolean

    /** True if the widget at [appWidgetId] has a configuration screen that can be opened again. */
    fun canConfigure(appWidgetId: Int): Boolean = false

    /** For edits that never touch Hosted widgets. */
    object None : WidgetHost {
        override fun installedProviders(): List<WidgetProviderInfo> = emptyList()
        override fun allocateId(): Int = error("No widget host")
        override fun deleteId(appWidgetId: Int) = Unit
        override fun allocatedIds(): Set<Int> = emptySet()
        override fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider): Boolean = false
        override fun isBound(appWidgetId: Int): Boolean = false
    }
}

/** Frees the ids of Hosted widgets that went away with their Page, through this host. */
fun WidgetHost.asIdReleaser(): HostedWidgetIdReleaser = HostedWidgetIdReleaser { ids -> ids.forEach(::deleteId) }

/**
 * One widget the user can add, as the picker lists it.
 *
 * [needsConfiguration] is true when the widget's configuration screen runs before it is placed.
 */
data class WidgetProviderInfo(
    val provider: WidgetProvider,
    val label: String,
    val appLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val needsConfiguration: Boolean = false,
)
