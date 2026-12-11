package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.PageTarget
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.coroutines.flow.first

/**
 * Places a widget another app asked to pin (CONFIRM_PIN_APPWIDGET) on the current Page, at the
 * first free cell. Allocates a widget id and hands it to [accept], which accepts the request with it
 * (that is what binds the widget). Returns false, with the id freed, when the request is refused or
 * the Page has no room.
 */
class PinWidgetUseCase(
    private val repository: PageLayoutRepository,
    private val addHostedWidget: AddHostedWidgetUseCase,
    private val widgetHost: WidgetHost,
) {
    suspend operator fun invoke(
        provider: WidgetProvider,
        minWidthDp: Int,
        minHeightDp: Int,
        accept: (appWidgetId: Int) -> Boolean,
    ): Boolean {
        val appWidgetId = widgetHost.allocateId()
        if (!accept(appWidgetId)) {
            widgetHost.deleteId(appWidgetId)
            return false
        }
        val layout = repository.layout.first()
        // addHostedWidget frees the id itself when the Page has no room.
        return addHostedWidget(
            target = PageTarget(layout.currentPage.id, layout.grid),
            widget = HostedWidget(appWidgetId, provider),
            minWidthDp = minWidthDp,
            minHeightDp = minHeightDp,
        ) != null
    }
}
