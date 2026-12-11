package io.github.woxakv.koreaderlauncher.domain.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingTimeEstimatorTest {

    @Test
    fun `estimates remaining time from verified L'Attentat statistics data`() {
        // Real values from statistics.sqlite3: pages=364, MAX(page)=176,
        // total_read_time=8688s, total_read_pages=148 -> ~184min, close to
        // (not exact against) KOReader's own displayed "2h 59m".
        val seconds = ReadingTimeEstimator.estimateSecondsRemaining(
            totalPages = 364,
            currentPage = 176,
            totalReadTimeSeconds = 8688,
            totalReadPages = 148,
        )

        assertEquals(11036L, seconds)
    }

    @Test
    fun `uses the recent pace when enough pages were read recently`() {
        // All time: 60s a page. Recently: 30s a page. 100 pages left.
        val seconds = ReadingTimeEstimator.estimateSecondsRemaining(
            totalPages = 200,
            currentPage = 100,
            totalReadTimeSeconds = 6000,
            totalReadPages = 100,
            recentReadTimeSeconds = 600,
            recentReadPages = 20,
        )

        assertEquals(3000L, seconds)
    }

    @Test
    fun `keeps the whole history pace when too few pages were read recently`() {
        val seconds = ReadingTimeEstimator.estimateSecondsRemaining(
            totalPages = 200,
            currentPage = 100,
            totalReadTimeSeconds = 6000,
            totalReadPages = 100,
            recentReadTimeSeconds = 60,
            recentReadPages = 3,
        )

        assertEquals(6000L, seconds)
    }

    @Test
    fun `finish days follow the average time per day over the recent window`() {
        // 14 days of 1h each: 3600s a day. 10800s left is 3 days.
        assertEquals(3, ReadingTimeEstimator.estimateDaysToFinish(10_800, 50_400, 40))
        assertEquals(null, ReadingTimeEstimator.estimateDaysToFinish(10_800, 50_400, 3))
        assertEquals(null, ReadingTimeEstimator.estimateDaysToFinish(null, 50_400, 40))
        assertEquals(null, ReadingTimeEstimator.estimateDaysToFinish(0, 50_400, 40))
        assertEquals(null, ReadingTimeEstimator.estimateDaysToFinish(10_000_000, 50_400, 40))
    }

    @Test
    fun `returns null when there is no reading history`() {
        val seconds = ReadingTimeEstimator.estimateSecondsRemaining(
            totalPages = 364,
            currentPage = 0,
            totalReadTimeSeconds = 0,
            totalReadPages = 0,
        )

        assertNull(seconds)
    }

    @Test
    fun `clamps remaining pages to zero when current page exceeds total`() {
        val seconds = ReadingTimeEstimator.estimateSecondsRemaining(
            totalPages = 100,
            currentPage = 150,
            totalReadTimeSeconds = 1000,
            totalReadPages = 100,
        )

        assertEquals(0L, seconds)
    }
}
