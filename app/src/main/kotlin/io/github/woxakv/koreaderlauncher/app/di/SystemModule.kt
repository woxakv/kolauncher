package io.github.woxakv.koreaderlauncher.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.app.system.AndroidScreenLocker
import io.github.woxakv.koreaderlauncher.app.system.AndroidSystemPanels
import io.github.woxakv.koreaderlauncher.domain.gestures.ScreenLocker
import io.github.woxakv.koreaderlauncher.domain.gestures.SystemPanels

/** Bound here because they need the app's own Android components (accessibility service, device admin). */
@Module
@InstallIn(SingletonComponent::class)
abstract class SystemModule {

    @Binds
    abstract fun bindScreenLocker(impl: AndroidScreenLocker): ScreenLocker

    @Binds
    abstract fun bindSystemPanels(impl: AndroidSystemPanels): SystemPanels
}
