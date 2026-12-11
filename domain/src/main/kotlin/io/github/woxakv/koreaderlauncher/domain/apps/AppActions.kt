package io.github.woxakv.koreaderlauncher.domain.apps

/** Things the launcher asks the system to do with an installed app. */
interface AppActions {
    fun launch(app: AppId)
    fun openAppInfo(app: AppId)

    /** Asks the system to uninstall the app; the user confirms in a system dialog. */
    fun uninstall(app: AppId)
}
