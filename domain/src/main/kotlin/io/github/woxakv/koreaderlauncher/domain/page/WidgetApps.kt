package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppId

/**
 * The app the user chose for a tap on this widget, or null when the tap should open the system's
 * own screen instead. An App List has no app of its own: each entry opens its own.
 */
fun LauncherWidget.chosenApp(): AppId? = when (this) {
    is LauncherWidget.Clock -> app
    is LauncherWidget.AppList -> null
}

/** A tap on a Clock: opens the app the user chose for it. */
class LaunchWidgetAppUseCase(private val appActions: AppActions) {
    /**
     * Launches [widget]'s chosen app (see [chosenApp]). False when there is none, so the caller
     * opens the system's own screen (alarms) instead.
     */
    operator fun invoke(widget: LauncherWidget?): Boolean {
        val app = widget?.chosenApp() ?: return false
        appActions.launch(app)
        return true
    }
}
