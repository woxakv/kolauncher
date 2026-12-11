package io.github.woxakv.koreaderlauncher.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.gestures.DataStoreGestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository

/** The Page's gesture bindings. ScreenLocker and SystemPanels are bound in the app module. */
@Module
@InstallIn(SingletonComponent::class)
abstract class GesturesModule {

    @Binds
    abstract fun bindGestureBindingsRepository(impl: DataStoreGestureBindingsRepository): GestureBindingsRepository
}
