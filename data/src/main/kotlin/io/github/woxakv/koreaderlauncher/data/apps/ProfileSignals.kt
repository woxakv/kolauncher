package io.github.woxakv.koreaderlauncher.data.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Classifies a profile the way the drawer sections it. */
internal fun LauncherApps.profileTypeOf(user: UserHandle): ProfileType = when {
    user == Process.myUserHandle() -> ProfileType.PERSONAL
    isPrivateSpace(user) -> ProfileType.PRIVATE
    else -> ProfileType.WORK
}

private fun LauncherApps.isPrivateSpace(user: UserHandle): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
    return runCatching { getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE }
        .getOrDefault(false)
}

/**
 * Emits once straight away, then whenever a profile is paused, resumed,
 * locked, unlocked, added or removed. Work profiles report through the
 * managed-profile broadcasts; Private Space (Android 15+) through the
 * generic profile ones, which reach only the default home app holding
 * ACCESS_HIDDEN_PROFILES.
 */
internal fun Context.profileChanges(): Flow<Unit> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(Unit)
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
        addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
        addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
        addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
        addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            addAction(Intent.ACTION_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_PROFILE_ADDED)
            addAction(Intent.ACTION_PROFILE_REMOVED)
        }
    }
    // System broadcasts still reach a not-exported receiver.
    ContextCompat.registerReceiver(this@profileChanges, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    trySend(Unit)
    awaitClose { unregisterReceiver(receiver) }
}
