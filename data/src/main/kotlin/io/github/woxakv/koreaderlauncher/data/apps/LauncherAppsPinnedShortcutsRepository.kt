package io.github.woxakv.koreaderlauncher.data.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import javax.inject.Inject

/**
 * Shortcuts pinned to this launcher, read through LauncherApps. Only the default home app may read
 * them (LauncherApps.hasShortcutHostPermission); otherwise the list is empty.
 */
class LauncherAppsPinnedShortcutsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
) : PinnedShortcutsRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun pinnedShortcuts(): Flow<List<PinnedShortcut>> = merge(shortcutChanges(), context.profileChanges())
        .conflate()
        .mapLatest { loadShortcuts() }
        .flowOn(dispatchers.io)

    override fun launch(shortcut: ShortcutId) {
        runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.shortcutId, null, null, userFor(shortcut))
        }.onFailure { Log.w(TAG, "Could not launch shortcut ${shortcut.shortcutId}", it) }
    }

    /** LauncherApps can only set the whole pinned list of a package, so re-pin every other one. */
    override fun unpin(shortcut: ShortcutId) {
        runCatching {
            val user = userFor(shortcut)
            val query = LauncherApps.ShortcutQuery()
                .setPackage(shortcut.packageName)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val keep = launcherApps.getShortcuts(query, user).orEmpty()
                .map { it.id }
                .filter { it != shortcut.shortcutId }
            launcherApps.pinShortcuts(shortcut.packageName, keep, user)
        }.onFailure { Log.w(TAG, "Could not unpin shortcut ${shortcut.shortcutId}", it) }
    }

    /** Emits once straight away, then once per shortcut change. */
    private fun shortcutChanges(): Flow<Unit> = callbackFlow {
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
            override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    private fun loadShortcuts(): List<PinnedShortcut> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val query = LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        return launcherApps.profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val profile = launcherApps.profileTypeOf(user)
            // A locked or paused profile throws rather than returning an empty list.
            runCatching { launcherApps.getShortcuts(query, user).orEmpty() }
                .getOrDefault(emptyList())
                .filter { it.isPinned && it.isEnabled }
                .map { info ->
                    PinnedShortcut(
                        id = ShortcutId(info.`package`, info.id, serial),
                        label = (info.shortLabel ?: info.longLabel ?: info.id).toString(),
                        profile = profile,
                    )
                }
        }.distinctBy { it.id }
    }

    private fun userFor(shortcut: ShortcutId): UserHandle =
        userManager.getUserForSerialNumber(shortcut.userSerial) ?: Process.myUserHandle()

    private companion object {
        const val TAG = "PinnedShortcuts"
    }
}
