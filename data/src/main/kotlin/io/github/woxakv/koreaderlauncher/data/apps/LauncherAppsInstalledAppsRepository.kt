package io.github.woxakv.koreaderlauncher.data.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledAppsRepository
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject

/**
 * Lists launchable activities for every user profile through LauncherApps,
 * and re-lists them whenever LauncherApps reports a package change, so the
 * drawer follows installs and removals while it is open.
 *
 * Profile changes (a work profile paused or resumed, Private Space locked
 * or unlocked) also re-list, since a locked Private Space lists no apps.
 */
class LauncherAppsInstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
) : InstalledAppsRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun installedApps(): Flow<List<InstalledApp>> = merge(packageChanges(), context.profileChanges())
        .conflate()
        .mapLatest { loadApps() }
        .flowOn(dispatchers.io)

    /** Emits once straight away, then once per package change. */
    private fun packageChanges(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageRemoved(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageChanged(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    private fun loadApps(): List<InstalledApp> {
        return launcherApps.profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val profile = launcherApps.profileTypeOf(user)
            launcherApps.getActivityList(null, user)
                .filter { it.applicationInfo.packageName != context.packageName }
                .map { it.toInstalledApp(serial, profile) }
        }
    }

    private fun LauncherActivityInfo.toInstalledApp(userSerial: Long, profile: ProfileType): InstalledApp {
        val isSystemApp = applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
        return InstalledApp(
            id = AppId(
                packageName = componentName.packageName,
                activityName = componentName.className,
                userSerial = userSerial,
            ),
            label = label.toString(),
            profile = profile,
            canUninstall = profile == ProfileType.PERSONAL && !isSystemApp,
        )
    }
}
