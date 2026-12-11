package io.github.woxakv.koreaderlauncher.data.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.data.local.datastore.DataStoreWordOfTheDayStore
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabularyRepository
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDayStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WordOfTheDayModule {

    @Binds
    abstract fun bindWordOfTheDayStore(impl: DataStoreWordOfTheDayStore): WordOfTheDayStore

    companion object {
        /** One instance, so that its lock covers every widget. */
        @Provides
        @Singleton
        fun provideGetWordOfTheDayUseCase(
            storageAccess: StorageAccessRepository,
            vocabulary: VocabularyRepository,
            filter: VocabFilterRepository,
            definitions: VocabDefinitionRepository,
            store: WordOfTheDayStore,
            time: TimeProvider,
        ): GetWordOfTheDayUseCase =
            GetWordOfTheDayUseCase(storageAccess, vocabulary, filter, definitions, store, time)

        @Provides
        fun provideGetHighlightOfTheDayUseCase(library: LibraryRepository, time: TimeProvider) =
            GetHighlightOfTheDayUseCase(library, time)
    }
}
