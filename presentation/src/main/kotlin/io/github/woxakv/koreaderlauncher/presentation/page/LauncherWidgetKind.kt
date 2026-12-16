package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.annotation.StringRes
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget

/**
 * The Launcher widgets the user can add, in the order the Page menu and Settings list them. A new
 * Launcher widget type adds an entry here and shows up in both.
 */
enum class LauncherWidgetKind(@StringRes val label: Int, val create: () -> LauncherWidget) {
    CLOCK(R.string.widget_clock, { LauncherWidget.Clock() }),
    APP_LIST(R.string.widget_app_list, { LauncherWidget.AppList() }),
}
