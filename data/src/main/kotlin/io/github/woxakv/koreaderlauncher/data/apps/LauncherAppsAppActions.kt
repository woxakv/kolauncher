package io.github.woxakv.koreaderlauncher.data.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import javax.inject.Inject

/**
 * Starts apps through LauncherApps, which works across user profiles and
 * needs no package-visibility entry for the target app.
 */
class LauncherAppsAppActions @Inject constructor(
    @ApplicationContext private val context: Context,
) : AppActions {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    override fun launch(app: AppId) {
        val user = userFor(app)
        // An app update can rename its launcher activity: fall back to whatever
        // activity the package now exposes rather than failing silently.
        val component = launcherApps.getActivityList(app.packageName, user)
            .map { it.componentName }
            .firstOrNull { it.className == app.activityName }
            ?: launcherApps.getActivityList(app.packageName, user).firstOrNull()?.componentName
            ?: return
        runCatching { launcherApps.startMainActivity(component, user, null, null) }
            .onFailure { Log.w(TAG, "Could not launch $component", it) }
    }

    override fun openAppInfo(app: AppId) {
        val component = ComponentName(app.packageName, app.activityName)
        runCatching { launcherApps.startAppDetailsActivity(component, userFor(app), null, null) }
            .onFailure { Log.w(TAG, "Could not open App info for ${app.packageName}", it) }
    }

    override fun uninstall(app: AppId) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No uninstaller for ${app.packageName}", e)
            openAppInfo(app)
        }
    }

    /** Falls back to the current user if the profile has since been removed. */
    private fun userFor(app: AppId): UserHandle =
        userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()

    private companion object {
        const val TAG = "AppActions"
    }
}
