package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The installed apps as the user has arranged them: hidden apps split out
 * and renamed labels applied. Every screen that lists apps (the drawer, the
 * hidden-apps view, App List and other app pickers) reads apps from here
 * rather than from [InstalledAppsRepository], so a rename shows everywhere.
 */
class AppCatalog(
    private val installedApps: InstalledAppsRepository,
    private val overrides: AppOverridesRepository,
) {
    /** Apps not hidden, with renamed labels. Unsorted: see [searchByLabel]. */
    fun visibleApps(): Flow<List<InstalledApp>> = appsWhere(hidden = false)

    /** Apps the user hid from the drawer, with renamed labels. Unsorted. */
    fun hiddenApps(): Flow<List<InstalledApp>> = appsWhere(hidden = true)

    suspend fun hide(app: AppId) = overrides.setHidden(app, hidden = true)

    suspend fun unhide(app: AppId) = overrides.setHidden(app, hidden = false)

    /** Renames the app; a blank [label] restores the app's own label. */
    suspend fun rename(app: AppId, label: String) =
        overrides.setLabel(app, label.trim().ifEmpty { null })

    private fun appsWhere(hidden: Boolean): Flow<List<InstalledApp>> =
        combine(installedApps.installedApps(), overrides.overrides) { apps, overrides ->
            apps.filter { (it.id in overrides.hidden) == hidden }
                .map { app -> overrides.labels[app.id]?.let { app.copy(label = it) } ?: app }
        }
}
