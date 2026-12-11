package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeInstalledAppsRepository(apps: List<InstalledApp>) : InstalledAppsRepository {
    val apps = MutableStateFlow(apps)
    override fun installedApps(): Flow<List<InstalledApp>> = apps
}

class FakeAppOverridesRepository : AppOverridesRepository {
    private val state = MutableStateFlow(AppOverrides())
    override val overrides: Flow<AppOverrides> = state

    override suspend fun setHidden(app: AppId, hidden: Boolean) {
        state.update { it.copy(hidden = if (hidden) it.hidden + app else it.hidden - app) }
    }

    override suspend fun setLabel(app: AppId, label: String?) {
        state.update { it.copy(labels = if (label == null) it.labels - app else it.labels + (app to label)) }
    }
}
