package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost

/**
 * The widget host lives here rather than in data because the views Hosted widgets are drawn with
 * come from it.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class HostedWidgetModule {

    @Binds
    abstract fun bindWidgetHost(impl: LauncherWidgetHost): WidgetHost

    companion object {
        @Provides
        @OwnPackageName
        fun provideOwnPackageName(@ApplicationContext context: Context): String = context.packageName
    }
}

/** Reaches the widget host from composables, which Hilt cannot inject. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface LauncherWidgetHostEntryPoint {
    fun launcherWidgetHost(): LauncherWidgetHost
}
