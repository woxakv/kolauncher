package io.github.woxakv.koreaderlauncher.app

import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.woxakv.koreaderlauncher.app.widget.WidgetAccentSync
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreaderlauncher.domain.widgets.ReconcileHostedWidgetsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class KoreaderLauncherApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var reconcileHostedWidgets: ReconcileHostedWidgetsUseCase

    @Inject
    lateinit var appearanceSettings: AppearanceSettingsRepository

    @Inject
    lateinit var widgetRefresh: WidgetRefreshScheduler

    @Inject
    lateinit var widgetAccentSync: WidgetAccentSync

    override fun onCreate() {
        super.onCreate()
        // Frees widget ids leaked by a crash mid-add or by a removed Page; once per process.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            runCatching { reconcileHostedWidgets() }
                .onFailure { Log.w("KoreaderLauncher", "Hosted widget reconciliation failed", it) }
        }
        // Reading widgets are drawn in the launcher's theme and Paper and Ink, so redraw them when those change.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            appearanceSettings.appearance.map { it.theme to WidgetPaperInk.signatureOf(it) }.distinctUntilChanged().drop(1)
                .collect { widgetRefresh.requestImmediateRefresh() }
        }
        // The Accent the Reading widgets draw is resolved here and stored, because a widget cannot
        // read Compose's dynamic colour. Runs at start and whenever the Accent setting changes.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            appearanceSettings.appearance.map { it.accentMode to it.accentColor }.distinctUntilChanged()
                .collect {
                    runCatching { widgetAccentSync.sync() }
                        .onFailure { Log.w("KoreaderLauncher", "Reading widget Accent sync failed", it) }
                }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
