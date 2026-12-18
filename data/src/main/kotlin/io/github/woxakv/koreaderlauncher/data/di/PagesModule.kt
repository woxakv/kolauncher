package io.github.woxakv.koreaderlauncher.data.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPagePresetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.PageNames
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.ItemIdGenerator
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemToPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.RemoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RemovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RenamePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.ResizeItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RestackItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.StepGridCellSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.page.StepPageSpacingUseCase
import io.github.woxakv.koreaderlauncher.domain.page.LaunchWidgetAppUseCase
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.page.TurnPageUseCase
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.page.SetItemCardUseCase
import io.github.woxakv.koreaderlauncher.domain.page.SetItemSpacingUseCase
import io.github.woxakv.koreaderlauncher.domain.page.UpdateLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import java.util.UUID

/** What is on a Page, and the list of Pages: one use case per change. */
@Module
@InstallIn(SingletonComponent::class)
object PagesModule {

    @Provides
    fun provideItemIdGenerator(): ItemIdGenerator = ItemIdGenerator { UUID.randomUUID().toString() }

    /** Ids are freed through the same host the Page draws Hosted widgets with. */
    @Provides
    fun provideHostedWidgetIdReleaser(widgetHost: WidgetHost): HostedWidgetIdReleaser = widgetHost.asIdReleaser()

    @Provides
    fun provideAddLauncherWidgetUseCase(repository: PageLayoutRepository, ids: ItemIdGenerator) =
        AddLauncherWidgetUseCase(repository, ids)

    @Provides
    fun provideAddHostedWidgetUseCase(
        repository: PageLayoutRepository,
        hostedWidgetIds: HostedWidgetIdReleaser,
        ids: ItemIdGenerator,
    ) = AddHostedWidgetUseCase(repository, hostedWidgetIds, ids)

    @Provides
    fun provideMoveItemUseCase(repository: PageLayoutRepository) = MoveItemUseCase(repository)

    @Provides
    fun provideMoveItemToPageUseCase(repository: PageLayoutRepository) = MoveItemToPageUseCase(repository)

    @Provides
    fun provideResizeItemUseCase(repository: PageLayoutRepository) = ResizeItemUseCase(repository)

    @Provides
    fun provideRemoveItemUseCase(repository: PageLayoutRepository, hostedWidgetIds: HostedWidgetIdReleaser) =
        RemoveItemUseCase(repository, hostedWidgetIds)

    @Provides
    fun provideRestackItemUseCase(repository: PageLayoutRepository) = RestackItemUseCase(repository)

    @Provides
    fun provideSetItemCardUseCase(repository: PageLayoutRepository) = SetItemCardUseCase(repository)

    @Provides
    fun provideSetItemSpacingUseCase(repository: PageLayoutRepository, widgetSettings: WidgetSettingsStore) =
        SetItemSpacingUseCase(repository, widgetSettings)

    @Provides
    fun provideUpdateLauncherWidgetUseCase(repository: PageLayoutRepository) = UpdateLauncherWidgetUseCase(repository)

    @Provides
    fun provideAddPageUseCase(repository: PageLayoutRepository, ids: ItemIdGenerator, names: PageNames) =
        AddPageUseCase(repository, ids, names)

    @Provides
    fun provideAddPagePresetUseCase(
        repository: PageLayoutRepository,
        ids: ItemIdGenerator,
        addLauncherWidget: AddLauncherWidgetUseCase,
        widgetHost: WidgetHost,
        addHostedWidget: AddHostedWidgetUseCase,
        @ApplicationContext context: Context,
        names: PageNames,
    ) = AddPagePresetUseCase(repository, ids, addLauncherWidget, widgetHost, addHostedWidget, context.packageName, names)

    @Provides
    fun provideRemovePageUseCase(repository: PageLayoutRepository, hostedWidgetIds: HostedWidgetIdReleaser) =
        RemovePageUseCase(repository, hostedWidgetIds)

    @Provides
    fun provideRenamePageUseCase(repository: PageLayoutRepository) = RenamePageUseCase(repository)

    @Provides
    fun provideMovePageUseCase(repository: PageLayoutRepository) = MovePageUseCase(repository)

    @Provides
    fun provideStepGridCellSizeUseCase(settings: LauncherSettingsRepository) = StepGridCellSizeUseCase(settings)

    @Provides
    fun provideStepPageSpacingUseCase(settings: LauncherSettingsRepository) = StepPageSpacingUseCase(settings)

    @Provides
    fun provideLaunchWidgetAppUseCase(appActions: AppActions) = LaunchWidgetAppUseCase(appActions)

    @Provides
    fun provideTurnPageUseCase(repository: PageLayoutRepository) = TurnPageUseCase(repository)
}
