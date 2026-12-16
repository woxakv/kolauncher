package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef

/** Each Launcher widget that picks the added font [id] for itself, with the Page it is on. */
fun PageLayout.launcherWidgetsUsing(id: String): List<Pair<LauncherWidget, Page>> {
    val font = FontRef.Added(id)
    return pages.flatMap { page ->
        page.items.mapNotNull { item ->
            when (val widget = item.widget) {
                is LauncherWidget.Clock -> widget.takeIf { font == it.timeFont || font == it.dateFont }
                is LauncherWidget.AppList -> widget.takeIf { font == it.font }
                is HostedWidget -> null
            }?.let { it to page }
        }
    }
}
