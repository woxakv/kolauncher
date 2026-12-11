package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import kotlinx.coroutines.flow.first

/**
 * Frees widget ids the host holds but no Page uses: ids leaked by a crash or process death between
 * allocating an id and placing its widget, or by a Page removed with Hosted widgets on it.
 *
 * Run once at process start. The host's ids are read before the layout, so an id allocated by a
 * picker that starts meanwhile is never freed under it.
 */
class ReconcileHostedWidgetsUseCase(
    private val repository: PageLayoutRepository,
    private val widgetHost: WidgetHost,
) {
    /** Returns the ids it freed. */
    suspend operator fun invoke(): Set<Int> {
        val held = widgetHost.allocatedIds()
        val used = repository.layout.first().pages
            .flatMap { it.items }
            .mapNotNull { (it.widget as? HostedWidget)?.appWidgetId }
            .toSet()
        val leaked = held - used
        leaked.forEach(widgetHost::deleteId)
        return leaked
    }
}
