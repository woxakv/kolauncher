package io.github.woxakv.koreaderlauncher.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.core.time.SystemTimeProvider
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider
}
