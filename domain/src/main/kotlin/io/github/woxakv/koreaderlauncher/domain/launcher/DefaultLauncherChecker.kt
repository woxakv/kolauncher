package io.github.woxakv.koreaderlauncher.domain.launcher

/**
 * Whether this app is currently the device's home app. Behind an interface so
 * ViewModels can be tested without Android's RoleManager or PackageManager.
 */
interface DefaultLauncherChecker {
    fun isDefaultLauncher(): Boolean
}
