package io.github.woxakv.koreaderlauncher.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.widgets.PinWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost

/** What PinItemActivity needs to place a widget another app asked to pin. */
@Module
@InstallIn(SingletonComponent::class)
object PinRequestsModule {

    @Provides
    fun providePinWidgetUseCase(
        repository: PageLayoutRepository,
        addHostedWidget: AddHostedWidgetUseCase,
        widgetHost: WidgetHost,
    ): PinWidgetUseCase = PinWidgetUseCase(repository, addHostedWidget, widgetHost)
}
