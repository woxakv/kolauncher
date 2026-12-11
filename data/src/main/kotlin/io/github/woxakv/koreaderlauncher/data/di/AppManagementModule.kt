package io.github.woxakv.koreaderlauncher.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.apps.DataStoreAppOverridesRepository
import io.github.woxakv.koreaderlauncher.data.apps.LauncherAppsPinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.data.apps.LauncherAppsUserProfilesRepository
import io.github.woxakv.koreaderlauncher.data.apps.StoredAppOverrides
import io.github.woxakv.koreaderlauncher.data.apps.appOverridesDataStore
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledAppsRepository
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/** Hidden and renamed apps, and the user's profiles. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppManagementModule {

    @Binds
    abstract fun bindAppOverridesRepository(impl: DataStoreAppOverridesRepository): AppOverridesRepository

    @Binds
    abstract fun bindUserProfilesRepository(impl: LauncherAppsUserProfilesRepository): UserProfilesRepository

    @Binds
    abstract fun bindPinnedShortcutsRepository(impl: LauncherAppsPinnedShortcutsRepository): PinnedShortcutsRepository

    companion object {
        @Provides
        @Singleton
        fun provideAppOverridesDataStore(@ApplicationContext context: Context): DataStore<StoredAppOverrides> =
            appOverridesDataStore(CoroutineScope(Dispatchers.IO + SupervisorJob())) {
                context.dataStoreFile("app_overrides.pb")
            }

        @Provides
        fun provideAppCatalog(
            installedApps: InstalledAppsRepository,
            overrides: AppOverridesRepository,
        ): AppCatalog = AppCatalog(installedApps, overrides)
    }
}
