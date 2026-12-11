package io.github.woxakv.koreaderlauncher.domain.apps

/**
 * Identifies one launchable activity for one user profile. [userSerial] is
 * the profile's serial number (UserManager.getSerialNumberForUser), which,
 * unlike a UserHandle, is stable across reboots and safe to persist. Use this
 * as the key wherever an app is stored (App List widgets, hidden and renamed
 * apps, gesture targets).
 */
data class AppId(
    val packageName: String,
    val activityName: String,
    val userSerial: Long,
)

/**
 * A launchable app as listed in the app drawer.
 *
 * [profile] says which of the user's profiles the app belongs to.
 * [canUninstall] is false for system apps and secondary-profile apps, which
 * can only be managed from their App info screen.
 */
data class InstalledApp(
    val id: AppId,
    val label: String,
    val profile: ProfileType = ProfileType.PERSONAL,
    val canUninstall: Boolean = true,
) {
    val isMainProfile: Boolean get() = profile == ProfileType.PERSONAL
}

/**
 * The label to show for [app] among these apps: its (possibly renamed) label, or its package name
 * when it isn't here (uninstalled, hidden from this list, or its profile is gone).
 */
fun List<InstalledApp>.labelOf(app: AppId): String = firstOrNull { it.id == app }?.label ?: app.packageName
