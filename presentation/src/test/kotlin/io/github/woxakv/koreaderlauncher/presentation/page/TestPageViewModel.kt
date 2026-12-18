package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.LaunchWidgetAppUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemToPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RemoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.ResizeItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RestackItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.TurnPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.ItemIdGenerator
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.SetItemCardUseCase
import io.github.woxakv.koreaderlauncher.domain.page.SetItemSpacingUseCase
import io.github.woxakv.koreaderlauncher.domain.page.UpdateLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.asIdReleaser
import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository

/** A [PageViewModel] wired to the real use cases over [layoutRepository]. */
internal fun testPageViewModel(
    layoutRepository: FakePageLayoutRepository,
    launcherSettings: LauncherSettingsRepository = FakeLauncherSettingsRepository(),
    host: WidgetHost = WidgetHost.None,
    appActions: AppActions = FakeAppActions(),
    ids: ItemIdGenerator = ItemIdGenerator { "item-${nextTestItemId++}" },
) = PageViewModel(
    layoutRepository = layoutRepository,
    launcherSettings = launcherSettings,
    addLauncherWidget = AddLauncherWidgetUseCase(layoutRepository, ids),
    addHostedWidget = AddHostedWidgetUseCase(layoutRepository, host.asIdReleaser(), ids),
    moveItem = MoveItemUseCase(layoutRepository),
    moveItemToPage = MoveItemToPageUseCase(layoutRepository),
    resizeItem = ResizeItemUseCase(layoutRepository),
    removeItem = RemoveItemUseCase(layoutRepository, host.asIdReleaser()),
    restackItem = RestackItemUseCase(layoutRepository),
    updateWidget = UpdateLauncherWidgetUseCase(layoutRepository),
    setItemCard = SetItemCardUseCase(layoutRepository),
    setItemSpacing = SetItemSpacingUseCase(
        layoutRepository,
        object : WidgetSettingsStore {
            override suspend fun read(widget: HostedWidget) = emptyMap<String, Any>()
            override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) = Unit
        },
    ),
    addPage = AddPageUseCase(layoutRepository, ItemIdGenerator { java.util.UUID.randomUUID().toString() }),
    turnPage = TurnPageUseCase(layoutRepository),
    launchWidgetApp = LaunchWidgetAppUseCase(appActions),
)

private var nextTestItemId = 0
