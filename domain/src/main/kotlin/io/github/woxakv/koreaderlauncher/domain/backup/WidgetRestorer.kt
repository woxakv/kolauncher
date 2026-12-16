package io.github.woxakv.koreaderlauncher.domain.backup

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost

/**
 * A Hosted widget as a Backup lists it: where it was ([item], whose widget has no id yet), what to
 * call it and, for a Reading widget, its [settings].
 */
data class BackupWidget(
    val label: String,
    val pageId: String,
    val item: PageItem,
    val settings: Map<String, Any> = emptyMap(),
)

sealed interface WidgetRestoreStep {
    /** Android needs the user to allow [appWidgetId]; answer with [WidgetRestorer.onPermissionResult]. */
    data class AskPermission(val appWidgetId: Int, val provider: WidgetProvider) : WidgetRestoreStep

    /** Every widget is placed but the [missing] ones, by label. */
    data class Finished(val missing: List<String>) : WidgetRestoreStep
}

/**
 * Puts a Backup's Hosted widgets back on their Pages, one at a time: each gets a new id, is bound,
 * is given its settings and placed. One that can't be is left out. Once the user refuses the
 * permission it is not asked for again.
 */
class WidgetRestorer(
    private val host: WidgetHost,
    private val pages: PageLayoutRepository,
    private val settings: WidgetSettingsStore,
) {
    private class Pending(val widget: BackupWidget, val appWidgetId: Int, val provider: WidgetProvider)

    private val queue = ArrayDeque<BackupWidget>()
    private val missing = mutableListOf<String>()
    private var pending: Pending? = null
    private var refused = false

    suspend fun start(widgets: List<BackupWidget>): WidgetRestoreStep {
        queue.clear()
        queue.addAll(widgets)
        missing.clear()
        pending = null
        refused = false
        return advance()
    }

    suspend fun onPermissionResult(): WidgetRestoreStep {
        val asked = pending ?: return advance()
        pending = null
        // Asked of the host: some systems don't set the dialog's result code reliably.
        if (host.isBound(asked.appWidgetId)) {
            place(asked)
        } else {
            refused = true
            leaveOut(asked)
        }
        return advance()
    }

    private suspend fun advance(): WidgetRestoreStep {
        val installed = host.installedProviders().mapTo(mutableSetOf()) { it.provider }
        while (queue.isNotEmpty()) {
            val widget = queue.removeFirst()
            val provider = (widget.item.widget as? HostedWidget)?.provider
            if (provider == null || provider !in installed) {
                missing += widget.label
                continue
            }
            val next = Pending(widget, host.allocateId(), provider)
            when {
                host.bindIfAllowed(next.appWidgetId, provider) -> place(next)
                refused -> leaveOut(next)
                else -> {
                    pending = next
                    return WidgetRestoreStep.AskPermission(next.appWidgetId, provider)
                }
            }
        }
        return WidgetRestoreStep.Finished(missing.toList())
    }

    private suspend fun place(bound: Pending) {
        val widget = HostedWidget(bound.appWidgetId, bound.provider)
        var placed = false
        pages.update { layout ->
            placed = layout.pages.any { it.id == bound.widget.pageId }
            layout.copy(
                pages = layout.pages.map { page ->
                    if (page.id != bound.widget.pageId) page
                    else page.copy(items = page.items + bound.widget.item.copy(widget = widget))
                },
            )
        }
        if (!placed) return leaveOut(bound)
        if (bound.widget.settings.isNotEmpty()) {
            // The widget is there either way; with no settings it shows its defaults.
            runCatching { settings.write(widget, bound.widget.settings) }
        }
    }

    private fun leaveOut(widget: Pending) {
        host.deleteId(widget.appWidgetId)
        missing += widget.widget.label
    }
}
