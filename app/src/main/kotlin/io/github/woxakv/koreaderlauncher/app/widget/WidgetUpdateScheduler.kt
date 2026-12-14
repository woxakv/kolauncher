package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.scheduler.ReadingWidgetRefresher
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * 15-minute refresh interval - Android's hard floor for periodic background
 * work (`PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS`), used to keep
 * the widget as current as possible without visible e-ink ghosting or
 * excessive battery cost on the Palma 2.
 */
class WidgetUpdateScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetRefreshScheduler, ReadingWidgetRefresher {
    override fun schedulePeriodicRefresh() {
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
            .setInitialDelay(ONUPDATE_HEADSTART_DELAY_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /**
     * The periodic job above is at the mercy of the OS's battery/Doze
     * throttling, which can be aggressive on e-ink devices - a stale widget
     * would otherwise only recover whenever the OS next lets the periodic
     * job run, which can be a long, unpredictable wait. Opening the app is
     * a reliable moment to force a refresh regardless of that throttling.
     */
    override fun requestImmediateRefresh() {
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInitialDelay(ONUPDATE_HEADSTART_DELAY_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    /**
     * The return-home path (RefreshReadingWidgetsOnReturnHomeUseCase, which throttles before
     * calling this). No head-start delay, so pressing Home shows current progress at once, and
     * KEEP rather than REPLACE, so repeated Home presses never push a pending refresh back.
     */
    override fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            RETURN_HOME_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /**
     * Replaces one still waiting or running: only the newest return home matters, and a cut-short
     * read loses nothing.
     */
    override fun refreshLibraryReading() {
        // Here, not in the worker: a rescan already queued (KEEP) or a worker that never starts must
        // not leave a Bookshelf on the set it was left at.
        BookshelfSets.reset()
        enqueue(RefreshMode.LIBRARY_READING, LIBRARY_READING_WORK_NAME, ExistingWorkPolicy.REPLACE)
    }

    /**
     * For the "Rescan library" button and a settings screen opened before the first scan is done.
     * Asking again doesn't restart or queue behind a rescan under way.
     */
    override fun requestLibraryScan() = requestLibraryRescan()

    fun requestLibraryRescan() {
        enqueue(RefreshMode.LIBRARY_RESCAN, LIBRARY_RESCAN_WORK_NAME, ExistingWorkPolicy.KEEP)
    }

    /**
     * A rescan that starts from now, for a change just noticed, such as a missing file: one under way
     * may already have listed that folder, so this one runs after it.
     */
    fun requestLibraryRecheck() {
        enqueue(RefreshMode.LIBRARY_RESCAN, LIBRARY_RESCAN_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    /** Replaces one still waiting or running: only the newest vocabulary filter matters. */
    override fun refreshWordOfTheDay() {
        enqueue(RefreshMode.WORD_OF_THE_DAY, WORD_OF_THE_DAY_WORK_NAME, ExistingWorkPolicy.REPLACE)
    }

    private fun enqueue(mode: RefreshMode, name: String, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInputData(mode.toInputData())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(name, policy, request)
    }

    private companion object {
        const val LIBRARY_READING_WORK_NAME = "library_reading"
        const val LIBRARY_RESCAN_WORK_NAME = "library_rescan"
        const val WORD_OF_THE_DAY_WORK_NAME = "word_of_the_day_refresh"
        const val PERIODIC_WORK_NAME = "widget_refresh"
        const val IMMEDIATE_WORK_NAME = "widget_refresh_immediate"
        const val RETURN_HOME_WORK_NAME = "widget_refresh_return_home"

        /**
         * When a widget is freshly placed on the home screen, Android's own
         * `onUpdate()` callback starts a Glance session for it under the key
         * "appWidget-<id>" and enqueues that session's work via
         * `WorkManager.enqueueUniqueWork(sessionKey, ExistingWorkPolicy.REPLACE, ...)`.
         * If this scheduler's own refresh reaches that same widget ID within
         * the same few seconds, its `.update()` call legitimately cancels the
         * onUpdate()-triggered session mid-establishment via that same
         * per-widget-ID REPLACE policy, and it never recovers. Delaying this
         * app's own refresh gives onUpdate()'s session a head start so the two
         * don't race. 5 seconds is a starting estimate, not a verified-safe
         * number - tune here if on-device testing shows it isn't enough.
         */
        const val ONUPDATE_HEADSTART_DELAY_SECONDS = 5L
    }
}
