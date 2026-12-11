package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.SyncWidgetAccentUseCase
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreaderlauncher.presentation.settings.SystemAccentSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the Accent the Reading widgets draw with up to date. A widget cannot read Compose's dynamic
 * colour, so the app resolves the Accent (including the System colour, which follows the wallpaper)
 * and stores it; widgets read the stored value. Call [sync] when the app opens and when the Accent
 * setting changes. There is no wallpaper listener: opening the app picks up a new system colour.
 */
@Singleton
class WidgetAccentSync @Inject constructor(
    settings: AppearanceSettingsRepository,
    private val systemAccent: SystemAccentSource,
    private val widgetRefresh: WidgetRefreshScheduler,
) {
    private val syncAccent = SyncWidgetAccentUseCase(settings)

    /** Stores the resolved accent and, only if it changed, redraws every Reading widget. */
    suspend fun sync() {
        val changed = syncAccent(
            systemLight = systemAccent.systemColor(dark = false),
            systemDark = systemAccent.systemColor(dark = true),
            dynamicColorAvailable = systemAccent.available,
        )
        if (changed) widgetRefresh.requestImmediateRefresh()
    }
}
