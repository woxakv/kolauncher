package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget

/**
 * The Launcher widgets the user can add, in the order the Page menu and Settings list them. A new
 * Launcher widget type adds an entry here and shows up in both.
 */
enum class LauncherWidgetKind(val label: String, val create: () -> LauncherWidget) {
    CLOCK("Clock", { LauncherWidget.Clock() }),
    APP_LIST("App List", { LauncherWidget.AppList() }),
}
