package io.github.woxakv.koreaderlauncher.presentation.stats

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import io.github.woxakv.koreaderlauncher.domain.model.DailyReadingStat
import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary
import io.github.woxakv.koreaderlauncher.domain.model.StatsGranularity
import io.github.woxakv.koreaderlauncher.domain.repository.ReadingStatsRepository
import io.github.woxakv.koreaderlauncher.domain.usecase.BucketDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StatsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Counts invocations so tests can assert on how many times the stats were fetched. */
    private class CountingReadingStatsRepository(
        private val result: Try<List<DailyReadingStat>> = Try.Success(emptyList()),
    ) : ReadingStatsRepository {
        var callCount = 0
            private set

        /** The `forceRefresh` argument of every call, in order. */
        val forceRefreshArgs = mutableListOf<Boolean>()

        override suspend fun getDailyStats(days: Int, forceRefresh: Boolean): Try<List<DailyReadingStat>> {
            callCount++
            forceRefreshArgs += forceRefresh
            return result
        }
    }

    private class FakeLibrary(books: List<LibraryBook> = emptyList()) : LibraryRepository {
        override val books = MutableStateFlow(books)
        override val status = MutableStateFlow(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true))
        override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
        override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
    }

    private fun buildViewModel(
        repository: CountingReadingStatsRepository = CountingReadingStatsRepository(),
    ): Pair<StatsViewModel, CountingReadingStatsRepository> {
        val getDailyReadingStats = GetDailyReadingStatsUseCase(repository)
        val viewModel = StatsViewModel(
            getReadingStatsSummary = GetReadingStatsSummaryUseCase(getDailyReadingStats),
            getDailyReadingStats = getDailyReadingStats,
            bucketDailyReadingStats = BucketDailyReadingStatsUseCase(),
            library = FakeLibrary(),
        )
        return viewModel to repository
    }

    @Test
    fun `pages per minute is all-time pages over all-time minutes, and none without time`() {
        assertEquals(0.5, ReadingStatsSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, minutesAllTime = 200, pagesAllTime = 100).pagesPerMinute!!, 0.001)
        assertEquals(null, ReadingStatsSummary(0, 0, 0, 0, 0, 0, 0, 0, 0).pagesPerMinute)
    }

    @Test
    fun `initial load fills the summary and buckets from the KOReader stats`() = runTest(testDispatcher) {
        val today = LocalDate.now()
        val repository = CountingReadingStatsRepository(
            Try.Success(listOf(DailyReadingStat(date = today, pagesRead = 10, minutesRead = 20))),
        )
        val (viewModel, _) = buildViewModel(repository)

        assertEquals(null, viewModel.summary.value)

        advanceUntilIdle()

        assertEquals(20, viewModel.summary.value?.minutesToday)
        assertEquals(10, viewModel.summary.value?.pagesToday)
        assertTrue(viewModel.buckets.value.isNotEmpty())
    }

    @Test
    fun `a failed fetch shows empty stats`() = runTest(testDispatcher) {
        val (viewModel, _) = buildViewModel(
            CountingReadingStatsRepository(Try.Failure(KoreaderError.PermissionNotGranted)),
        )

        advanceUntilIdle()

        assertEquals(0, viewModel.summary.value?.minutesAllTime)
    }

    @Test
    fun `onGranularitySelected re-buckets without invoking the stats again`() = runTest(testDispatcher) {
        val today = LocalDate.now()
        val koreaderRepository = CountingReadingStatsRepository(
            Try.Success(listOf(DailyReadingStat(date = today, pagesRead = 10, minutesRead = 20))),
        )
        val (viewModel, repository) = buildViewModel(koreaderRepository)
        advanceUntilIdle()
        assertEquals(1, repository.callCount)

        viewModel.onGranularitySelected(StatsGranularity.YEAR)
        advanceUntilIdle()

        assertEquals(StatsGranularity.YEAR, viewModel.granularity.value)
        assertEquals(1, repository.callCount)
        assertTrue(viewModel.buckets.value.isNotEmpty())
    }

    @Test
    fun `onHeatmapMetricSelected re-renders the heatmap without invoking the stats again`() = runTest(testDispatcher) {
        val today = LocalDate.now()
        val koreaderRepository = CountingReadingStatsRepository(
            Try.Success(listOf(DailyReadingStat(date = today, pagesRead = 10, minutesRead = 20))),
        )
        val (viewModel, repository) = buildViewModel(koreaderRepository)
        advanceUntilIdle()
        assertEquals(1, repository.callCount)
        val bitmapAfterInitialLoad = viewModel.heatmapBitmap.value
        assertTrue(bitmapAfterInitialLoad != null)

        viewModel.onHeatmapMetricSelected(HeatmapMetric.TIME)
        advanceUntilIdle()

        assertEquals(HeatmapMetric.TIME, viewModel.heatmapMetric.value)
        assertEquals(1, repository.callCount)
        assertTrue(viewModel.heatmapBitmap.value != null)
    }

    @Test
    fun `refresh passes forceRefresh false down to the KOReader stats fetch`() = runTest(testDispatcher) {
        val (viewModel, koreaderRepository) = buildViewModel()
        advanceUntilIdle()
        koreaderRepository.forceRefreshArgs.clear()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf(false), koreaderRepository.forceRefreshArgs)
    }

    @Test
    fun `forceRefresh passes forceRefresh true down to the KOReader stats fetch`() = runTest(testDispatcher) {
        val (viewModel, koreaderRepository) = buildViewModel()
        advanceUntilIdle()
        // The automatic init load must not force.
        assertEquals(listOf(false), koreaderRepository.forceRefreshArgs)
        koreaderRepository.forceRefreshArgs.clear()

        viewModel.forceRefresh()
        advanceUntilIdle()

        assertEquals(listOf(true), koreaderRepository.forceRefreshArgs)
    }
}
