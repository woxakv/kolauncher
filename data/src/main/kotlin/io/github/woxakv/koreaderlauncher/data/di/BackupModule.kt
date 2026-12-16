package io.github.woxakv.koreaderlauncher.data.di

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.data.local.datastore.VocabDictionarySelectionLocalDataSource
import io.github.woxakv.koreaderlauncher.data.repository.VocabReviewRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.apps.DataStoreAppOverridesRepository
import io.github.woxakv.koreaderlauncher.data.apps.StoredAppOverrides
import androidx.datastore.core.DataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.backup.BackupManagerImpl
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetRestorer
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository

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
        launcher: LauncherSettingsRepository,
        apps: AppOverridesRepository,
        appStore: DataStore<StoredAppOverrides>,
        profiles: UserProfilesRepository,
        vocabFilter: VocabFilterRepository,
        dictionaries: VocabDictionarySelectionLocalDataSource,
        reviews: VocabReviewRepositoryImpl,
        widgetHost: WidgetHost,
        widgetSettings: WidgetSettingsStore,
        appLanguage: AppLanguageRepository,
    ): BackupManager = BackupManagerImpl(
        appearance, gestures, pages, fonts, hostedWidgetIds, launcher, apps, DataStoreAppOverridesRepository(appStore),
        profiles, vocabFilter, dictionaries, reviews, widgetHost, widgetSettings, appLanguage,
    )

    @Provides
    fun provideWidgetRestorer(host: WidgetHost, pages: PageLayoutRepository, settings: WidgetSettingsStore) =
        WidgetRestorer(host, pages, settings)
}
