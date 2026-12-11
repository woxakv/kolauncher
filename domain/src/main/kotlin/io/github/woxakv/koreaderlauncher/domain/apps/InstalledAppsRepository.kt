package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.Flow

/**
 * Every launchable app across the user's profiles, excluding this launcher
 * itself. Unsorted: sort and filter with [searchByLabel].
 *
 * These are the system's labels with nothing hidden: screens that list apps
 * should read [AppCatalog] instead, which applies the user's hidden apps and
 * renames.
 */
interface InstalledAppsRepository {
    /**
     * Emits the current list on collection, then again whenever an app is
     * installed, removed, updated, or a profile's apps become (un)available.
     */
    fun installedApps(): Flow<List<InstalledApp>>
}
