package io.github.woxakv.koreaderlauncher.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.backup.BackupManagerImpl
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository

/** Export and import of the Backup file. */
@Module
@InstallIn(SingletonComponent::class)
object BackupModule {

    @Provides
    fun provideBackupManager(
        appearance: AppearanceSettingsRepository,
        gestures: GestureBindingsRepository,
        pages: PageLayoutRepository,
        fonts: CustomFontStore,
        hostedWidgetIds: HostedWidgetIdReleaser,
    ): BackupManager = BackupManagerImpl(appearance, gestures, pages, fonts, hostedWidgetIds)
}
