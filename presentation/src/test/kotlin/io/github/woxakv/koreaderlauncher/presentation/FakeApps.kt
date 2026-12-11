package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledAppsRepository
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

fun installedApp(label: String, profile: ProfileType = ProfileType.PERSONAL, userSerial: Long = 0) = InstalledApp(
    id = AppId(packageName = "pkg.${label.lowercase().replace(" ", "")}", activityName = "Main", userSerial = userSerial),
    label = label,
    profile = profile,
)

class FakeInstalledAppsRepository(apps: List<InstalledApp>) : InstalledAppsRepository {
    val apps = MutableStateFlow(apps)
    override fun installedApps(): Flow<List<InstalledApp>> = apps
}

class FakeAppOverridesRepository : AppOverridesRepository {
    val state = MutableStateFlow(AppOverrides())
    override val overrides: Flow<AppOverrides> = state

    override suspend fun setHidden(app: AppId, hidden: Boolean) {
        state.update { it.copy(hidden = if (hidden) it.hidden + app else it.hidden - app) }
    }

    override suspend fun setLabel(app: AppId, label: String?) {
        state.update { it.copy(labels = if (label == null) it.labels - app else it.labels + (app to label)) }
    }
}

class FakeUserProfilesRepository(
    profiles: List<UserProfile> = listOf(UserProfile(serial = 0, type = ProfileType.PERSONAL, isPaused = false)),
) : UserProfilesRepository {
    val profiles = MutableStateFlow(profiles)
    val pauseRequests = mutableListOf<Pair<UserProfile, Boolean>>()

    override fun profiles(): Flow<List<UserProfile>> = profiles

    override fun setPaused(profile: UserProfile, paused: Boolean) {
        pauseRequests += profile to paused
    }
}

class FakeAppActions : AppActions {
    val launched = mutableListOf<AppId>()
    val infoOpened = mutableListOf<AppId>()
    val uninstalled = mutableListOf<AppId>()
    override fun launch(app: AppId) { launched += app }
    override fun openAppInfo(app: AppId) { infoOpened += app }
    override fun uninstall(app: AppId) { uninstalled += app }
}
