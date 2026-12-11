package io.github.woxakv.koreaderlauncher.data.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.UserManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject

/**
 * The user's profiles as LauncherApps reports them. Private Space appears
 * here only on Android 15+ when this app is the default home app and holds
 * ACCESS_HIDDEN_PROFILES; otherwise the system leaves it out.
 */
class LauncherAppsUserProfilesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
) : UserProfilesRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun profiles(): Flow<List<UserProfile>> = context.profileChanges()
        .conflate()
        .mapLatest { loadProfiles() }
        .distinctUntilChanged()
        .flowOn(dispatchers.io)

    private fun loadProfiles(): List<UserProfile> = launcherApps.profiles.map { user ->
        UserProfile(
            serial = userManager.getSerialNumberForUser(user),
            type = launcherApps.profileTypeOf(user),
            isPaused = userManager.isQuietModeEnabled(user),
        )
    }

    override fun setPaused(profile: UserProfile, paused: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val user = userManager.getUserForSerialNumber(profile.serial) ?: return
        // Needs the default home role (or MODIFY_QUIET_MODE); the system may
        // show its own credential screen before unlocking Private Space.
        runCatching { userManager.requestQuietModeEnabled(paused, user) }
            .onFailure { Log.w(TAG, "Could not change quiet mode for profile ${profile.serial}", it) }
    }

    private companion object {
        const val TAG = "UserProfiles"
    }
}
