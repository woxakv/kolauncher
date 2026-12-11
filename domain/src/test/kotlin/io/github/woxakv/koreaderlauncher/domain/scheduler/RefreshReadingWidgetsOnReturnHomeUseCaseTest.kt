package io.github.woxakv.koreaderlauncher.domain.scheduler

import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class RefreshReadingWidgetsOnReturnHomeUseCaseTest {

    private class FakeClock(var now: Instant) : TimeProvider {
        override fun now(): Instant = now
        override fun zone(): ZoneId = ZoneId.of("UTC")
        fun advance(duration: Duration) {
            now += duration
        }
    }

    private class FakeStore : LastReturnHomeRefreshStore {
        var lastRefreshAt: Instant? = null
        override suspend fun lastRefreshAt(): Instant? = lastRefreshAt
        override suspend fun setLastRefreshAt(instant: Instant) {
            lastRefreshAt = instant
        }
    }

    private class FakeRefresher : ReadingWidgetRefresher {
        var refreshes = 0
        var libraryReadingRefreshes = 0
        override fun refreshNow() {
            refreshes++
        }

        override fun refreshLibraryReading() {
            libraryReadingRefreshes++
        }
    }

    private val clock = FakeClock(Instant.parse("2026-12-07T18:00:00Z"))
    private val store = FakeStore()
    private val refresher = FakeRefresher()
    private val returnHome = RefreshReadingWidgetsOnReturnHomeUseCase(refresher, store, clock)

    @Test
    fun `the first return home refreshes the Reading widgets`() = runTest {
        returnHome()

        assertEquals(1, refresher.refreshes)
    }

    @Test
    fun `returning home again within five minutes does not refresh again`() = runTest {
        returnHome()
        clock.advance(Duration.ofMinutes(1))
        returnHome()
        clock.advance(Duration.ofMinutes(3).plusSeconds(59))
        returnHome()

        assertEquals(1, refresher.refreshes)
    }

    @Test
    fun `returning home five minutes after the last refresh refreshes again`() = runTest {
        returnHome()
        clock.advance(Duration.ofMinutes(5))
        returnHome()

        assertEquals(2, refresher.refreshes)
    }

    @Test
    fun `every return home re-reads the Library's history and progress, however soon`() = runTest {
        returnHome()
        clock.advance(Duration.ofSeconds(10))
        returnHome()
        returnHome()

        assertEquals(3, refresher.libraryReadingRefreshes)
        assertEquals(1, refresher.refreshes)
    }

    @Test
    fun `a refresh remembered from before a restart still throttles`() = runTest {
        store.lastRefreshAt = Instant.parse("2026-12-07T17:58:00Z")

        returnHome()

        assertEquals(0, refresher.refreshes)
    }

    @Test
    fun `a last refresh in the future, after the clock was set back, does not block refreshes`() = runTest {
        store.lastRefreshAt = Instant.parse("2026-12-08T09:00:00Z")

        returnHome()
        clock.advance(Duration.ofMinutes(1))
        returnHome()

        assertEquals(1, refresher.refreshes)
    }
}
