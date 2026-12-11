package io.github.woxakv.koreaderlauncher.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.app.widget.WidgetUpdateScheduler
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {

    @Binds
    abstract fun bindWidgetRefreshScheduler(impl: WidgetUpdateScheduler): WidgetRefreshScheduler
}
