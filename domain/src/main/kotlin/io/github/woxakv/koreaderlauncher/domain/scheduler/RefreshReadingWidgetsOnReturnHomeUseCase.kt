package io.github.woxakv.koreaderlauncher.domain.scheduler

import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import java.time.Duration
import java.time.Instant

/** Refreshes the launcher's own Reading widgets straight away, with no start delay. */
interface ReadingWidgetRefresher {
    fun refreshNow()

    /** Only what reading changed about the Library, without checking its folder. Cheap. */
    fun refreshLibraryReading()
}

/** When the home screen last refreshed the Reading widgets. Persisted, so it survives process death. */
interface LastReturnHomeRefreshStore {
    suspend fun lastRefreshAt(): Instant?
    suspend fun setLastRefreshAt(instant: Instant)
}

/**
 * Called each time the home screen comes to the foreground, so that closing KOReader and pressing
 * Home shows current progress.
 */
class RefreshReadingWidgetsOnReturnHomeUseCase(
    private val refresher: ReadingWidgetRefresher,
    private val store: LastReturnHomeRefreshStore,
    private val time: TimeProvider,
) {
    suspend operator fun invoke() {
        // Not throttled: closing a book must show at once on the widgets that show the Library.
        refresher.refreshLibraryReading()
        val now = time.now()
        val last = store.lastRefreshAt()
        // A last refresh in the future means the clock was set back; don't let it block refreshes.
        if (last != null && now >= last && now < last + THROTTLE_WINDOW) return
        refresher.refreshNow()
        store.setLastRefreshAt(now)
    }

    companion object {
        /** At most one full return-home refresh per window; the schedule and tap-to-refresh are not throttled. */
        val THROTTLE_WINDOW: Duration = Duration.ofMinutes(5)
    }
}
