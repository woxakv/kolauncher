package io.github.woxakv.koreaderlauncher.app.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.app.widget.WidgetUpdateScheduler
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.data.local.datastore.DataStoreLastReturnHomeRefreshStore
import io.github.woxakv.koreaderlauncher.domain.scheduler.LastReturnHomeRefreshStore
import io.github.woxakv.koreaderlauncher.domain.scheduler.ReadingWidgetRefresher
import io.github.woxakv.koreaderlauncher.domain.scheduler.RefreshReadingWidgetsOnReturnHomeUseCase

@Module
@InstallIn(SingletonComponent::class)
abstract class ReturnHomeRefreshModule {

    @Binds
    abstract fun bindReadingWidgetRefresher(impl: WidgetUpdateScheduler): ReadingWidgetRefresher

    @Binds
    abstract fun bindLastReturnHomeRefreshStore(impl: DataStoreLastReturnHomeRefreshStore): LastReturnHomeRefreshStore

    companion object {
        @Provides
        fun provideRefreshReadingWidgetsOnReturnHomeUseCase(
            refresher: ReadingWidgetRefresher,
            store: LastReturnHomeRefreshStore,
            time: TimeProvider,
        ): RefreshReadingWidgetsOnReturnHomeUseCase = RefreshReadingWidgetsOnReturnHomeUseCase(refresher, store, time)
    }
}
