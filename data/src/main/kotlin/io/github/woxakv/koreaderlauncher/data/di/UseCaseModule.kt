package io.github.woxakv.koreaderlauncher.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.onboarding.CompleteOnboardingUseCase
import io.github.woxakv.koreaderlauncher.domain.onboarding.ShouldShowOnboardingUseCase
import io.github.woxakv.koreaderlauncher.domain.repository.CurrentBookRepository
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.ReadingStatsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabReviewRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository
import io.github.woxakv.koreaderlauncher.domain.usecase.BucketDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetVocabDeckUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetVocabFilterOptionsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetVocabFilterSelectionUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetVocabLanguageOptionsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetVocabWordListUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GradeVocabCardUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.SetVocabFilterSelectionUseCase
import io.github.woxakv.koreaderlauncher.domain.widgets.ReconcileHostedWidgetsUseCase
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost

/**
 * Domain's UseCases are plain classes with no Hilt annotations (domain stays
 * framework-free), so this bridges construction for them here instead.
 */
@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    fun provideGetCurrentBookUseCase(repository: CurrentBookRepository): GetCurrentBookUseCase =
        GetCurrentBookUseCase(repository)

    @Provides
    fun provideGetDailyReadingStatsUseCase(
        repository: ReadingStatsRepository,
    ): GetDailyReadingStatsUseCase =
        GetDailyReadingStatsUseCase(repository)

    @Provides
    fun provideGetReadingStatsSummaryUseCase(
        getDailyReadingStats: GetDailyReadingStatsUseCase,
    ): GetReadingStatsSummaryUseCase =
        GetReadingStatsSummaryUseCase(getDailyReadingStats)

    @Provides
    fun provideHasKoreaderAccessUseCase(repository: StorageAccessRepository): HasKoreaderAccessUseCase =
        HasKoreaderAccessUseCase(repository)

    @Provides
    fun provideGrantKoreaderAccessUseCase(repository: StorageAccessRepository): GrantKoreaderAccessUseCase =
        GrantKoreaderAccessUseCase(repository)

    @Provides
    fun provideHasBooksAccessUseCase(repository: StorageAccessRepository): HasBooksAccessUseCase =
        HasBooksAccessUseCase(repository)

    @Provides
    fun provideGrantBooksAccessUseCase(repository: StorageAccessRepository): GrantBooksAccessUseCase =
        GrantBooksAccessUseCase(repository)

    @Provides
    fun provideRevokeKoreaderAccessUseCase(repository: StorageAccessRepository): RevokeKoreaderAccessUseCase =
        RevokeKoreaderAccessUseCase(repository)

    @Provides
    fun provideRevokeBooksAccessUseCase(repository: StorageAccessRepository): RevokeBooksAccessUseCase =
        RevokeBooksAccessUseCase(repository)

    @Provides
    fun provideGetVocabFilterSelectionUseCase(repository: VocabFilterRepository): GetVocabFilterSelectionUseCase =
        GetVocabFilterSelectionUseCase(repository)

    @Provides
    fun provideSetVocabFilterSelectionUseCase(repository: VocabFilterRepository): SetVocabFilterSelectionUseCase =
        SetVocabFilterSelectionUseCase(repository)

    @Provides
    fun provideGetVocabLanguageOptionsUseCase(
        repository: VocabDefinitionRepository,
    ): GetVocabLanguageOptionsUseCase =
        GetVocabLanguageOptionsUseCase(repository)

    @Provides
    fun provideGetVocabDeckUseCase(
        vocabularyRepository: VocabularyRepository,
        vocabReviewRepository: VocabReviewRepository,
        vocabFilterRepository: VocabFilterRepository,
        vocabDefinitionRepository: VocabDefinitionRepository,
    ): GetVocabDeckUseCase =
        GetVocabDeckUseCase(
            vocabularyRepository,
            vocabReviewRepository,
            vocabFilterRepository,
            vocabDefinitionRepository,
        )

    @Provides
    fun provideGetVocabWordListUseCase(
        vocabularyRepository: VocabularyRepository,
        vocabReviewRepository: VocabReviewRepository,
        vocabFilterRepository: VocabFilterRepository,
        vocabDefinitionRepository: VocabDefinitionRepository,
    ): GetVocabWordListUseCase =
        GetVocabWordListUseCase(
            vocabularyRepository,
            vocabReviewRepository,
            vocabFilterRepository,
            vocabDefinitionRepository,
        )

    @Provides
    fun provideGetVocabFilterOptionsUseCase(
        vocabularyRepository: VocabularyRepository,
        getVocabLanguageOptions: GetVocabLanguageOptionsUseCase,
    ): GetVocabFilterOptionsUseCase =
        GetVocabFilterOptionsUseCase(vocabularyRepository, getVocabLanguageOptions)

    @Provides
    fun provideGradeVocabCardUseCase(repository: VocabReviewRepository): GradeVocabCardUseCase =
        GradeVocabCardUseCase(repository)

    @Provides
    fun provideBucketDailyReadingStatsUseCase(): BucketDailyReadingStatsUseCase =
        BucketDailyReadingStatsUseCase()

    @Provides
    fun provideShouldShowOnboardingUseCase(
        settings: LauncherSettingsRepository,
        hasKoreaderAccess: HasKoreaderAccessUseCase,
    ): ShouldShowOnboardingUseCase = ShouldShowOnboardingUseCase(settings, hasKoreaderAccess)

    @Provides
    fun provideCompleteOnboardingUseCase(settings: LauncherSettingsRepository): CompleteOnboardingUseCase =
        CompleteOnboardingUseCase(settings)

    @Provides
    fun provideReconcileHostedWidgetsUseCase(
        repository: PageLayoutRepository,
        widgetHost: WidgetHost,
    ): ReconcileHostedWidgetsUseCase =
        ReconcileHostedWidgetsUseCase(repository, widgetHost)
}
