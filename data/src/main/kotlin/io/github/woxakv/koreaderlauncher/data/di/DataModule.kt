package io.github.woxakv.koreaderlauncher.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.apps.LauncherAppsAppActions
import io.github.woxakv.koreaderlauncher.data.apps.LauncherAppsInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.data.launcher.AndroidDefaultLauncherChecker
import io.github.woxakv.koreaderlauncher.data.repository.CurrentBookRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.AppearanceSettingsRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.LauncherSettingsRepositoryImpl
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.data.repository.PageLayoutRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.ReadingStatsRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.StorageAccessRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.VocabDefinitionRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.VocabFilterRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.VocabReviewRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.repository.VocabularyRepositoryImpl
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledAppsRepository
import io.github.woxakv.koreaderlauncher.domain.launcher.DefaultLauncherChecker
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.repository.CurrentBookRepository
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.ReadingStatsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabReviewRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCurrentBookRepository(impl: CurrentBookRepositoryImpl): CurrentBookRepository

    @Binds
    abstract fun bindReadingStatsRepository(impl: ReadingStatsRepositoryImpl): ReadingStatsRepository

    @Binds
    abstract fun bindStorageAccessRepository(impl: StorageAccessRepositoryImpl): StorageAccessRepository

    @Binds
    abstract fun bindVocabularyRepository(impl: VocabularyRepositoryImpl): VocabularyRepository

    @Binds
    abstract fun bindVocabReviewRepository(impl: VocabReviewRepositoryImpl): VocabReviewRepository

    @Binds
    abstract fun bindVocabFilterRepository(impl: VocabFilterRepositoryImpl): VocabFilterRepository

    @Binds
    abstract fun bindVocabDefinitionRepository(impl: VocabDefinitionRepositoryImpl): VocabDefinitionRepository

    @Binds
    abstract fun bindDefaultLauncherChecker(impl: AndroidDefaultLauncherChecker): DefaultLauncherChecker

    @Binds
    abstract fun bindPageLayoutRepository(impl: PageLayoutRepositoryImpl): PageLayoutRepository

    @Binds
    abstract fun bindInstalledAppsRepository(impl: LauncherAppsInstalledAppsRepository): InstalledAppsRepository

    @Binds
    abstract fun bindAppActions(impl: LauncherAppsAppActions): AppActions

    @Binds
    abstract fun bindLauncherSettingsRepository(impl: LauncherSettingsRepositoryImpl): LauncherSettingsRepository

    @Binds
    abstract fun bindAppearanceSettingsRepository(impl: AppearanceSettingsRepositoryImpl): AppearanceSettingsRepository
}
