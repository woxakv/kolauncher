package io.github.woxakv.koreaderlauncher.presentation.stats

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.model.DailyReadingStat
import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary
import io.github.woxakv.koreaderlauncher.domain.model.StatsBucket
import io.github.woxakv.koreaderlauncher.domain.model.StatsGranularity
import io.github.woxakv.koreaderlauncher.domain.usecase.BucketDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_GAP_HORIZONTAL_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_GAP_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_SIZE_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_DAYS
import io.github.woxakv.koreaderlauncher.presentation.widget.assignBuckets
import io.github.woxakv.koreaderlauncher.presentation.widget.render
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val getReadingStatsSummary: GetReadingStatsSummaryUseCase,
    private val getDailyReadingStats: GetDailyReadingStatsUseCase,
    private val bucketDailyReadingStats: BucketDailyReadingStatsUseCase,
    private val library: LibraryRepository,
) : ViewModel() {

    private val _summary = MutableStateFlow<ReadingStatsSummary?>(null)
    val summary: StateFlow<ReadingStatsSummary?> = _summary.asStateFlow()

    private val _buckets = MutableStateFlow<List<StatsBucket>>(emptyList())
    val buckets: StateFlow<List<StatsBucket>> = _buckets.asStateFlow()

    private val _granularity = MutableStateFlow(StatsGranularity.MONTH)
    val granularity: StateFlow<StatsGranularity> = _granularity.asStateFlow()

    private val _heatmapMetric = MutableStateFlow(HeatmapMetric.PAGES)
    val heatmapMetric: StateFlow<HeatmapMetric> = _heatmapMetric.asStateFlow()

    private val _heatmapBitmap = MutableStateFlow<Bitmap?>(null)
    val heatmapBitmap: StateFlow<Bitmap?> = _heatmapBitmap.asStateFlow()

    // The one-off ALL_TIME_LOOKBACK_DAYS fetch backing every period card and
    // both graphs' buckets - cached here so a granularity change re-buckets
    // in-memory instead of re-fetching (avoiding StatisticsDatabaseCopier's
    // full-DB-copy cost on every granularity tap).
    private var lastFetchedStats: List<DailyReadingStat> = emptyList()

    private var darkTheme = false

    /** The heatmap is a bitmap, so it has to be redrawn for the theme it is shown on. */
    fun onDarkThemeChanged(dark: Boolean) {
        if (dark == darkTheme) return
        darkTheme = dark
        if (_heatmapBitmap.value != null) renderHeatmap()
    }

    init {
        refresh()
    }

    /** Automatic on-open load - lets the copier skip an unchanged source. */
    fun refresh() = load(forceRefresh = false)

    /** The explicit Refresh action - always re-copies the source database. */
    fun forceRefresh() = load(forceRefresh = true)

    private fun load(forceRefresh: Boolean) {
        viewModelScope.launch { fetchAndDerive(forceRefresh) }
    }

    private suspend fun fetchAndDerive(forceRefresh: Boolean = false) {
        val today = LocalDate.now()
        // A failed fetch counts as no data, so the page shows empty rather than stale figures.
        lastFetchedStats = getDailyReadingStats(
            days = GetReadingStatsSummaryUseCase.ALL_TIME_LOOKBACK_DAYS,
            forceRefresh = forceRefresh,
        ).getOrNull().orEmpty()
        val libraryStatus = library.status.first()
        val finished = library.books.first().count { it.finished }.takeIf { libraryStatus.booksAccess && libraryStatus.scanned }
        _summary.value = getReadingStatsSummary.summarize(lastFetchedStats, today).copy(booksFinished = finished)
        _buckets.value = bucketDailyReadingStats(lastFetchedStats, _granularity.value, today)
        renderHeatmap()
    }

    /**
     * Only re-buckets the two graphs from the already-fetched
     * [lastFetchedStats] - no refetch. The 4 period cards are unaffected by
     * granularity and stay derived from the last [fetchAndDerive] call.
     */
    fun onGranularitySelected(granularity: StatsGranularity) {
        _granularity.value = granularity
        _buckets.value = bucketDailyReadingStats(lastFetchedStats, granularity, LocalDate.now())
    }

    /**
     * Re-renders the heatmap bitmap from the already-fetched
     * [lastFetchedStats] - no refetch. [assignBuckets] only reads the dates
     * within its own CALENDAR_GRID_GRAPH_DAYS-sized window, so passing the
     * larger ALL_TIME_LOOKBACK_DAYS-backed list is safe and avoids a second
     * StatisticsDatabaseCopier round trip.
     */
    private fun renderHeatmap() {
        val today = LocalDate.now()
        val valueSelector = if (_heatmapMetric.value == HeatmapMetric.TIME) {
            DailyReadingStat::minutesRead
        } else {
            DailyReadingStat::pagesRead
        }
        val buckets = assignBuckets(lastFetchedStats, CALENDAR_GRID_GRAPH_DAYS, today, valueSelector = valueSelector)
        _heatmapBitmap.value = render(
            buckets,
            CALENDAR_GRID_GRAPH_DAYS,
            today,
            CALENDAR_GRID_GRAPH_CELL_SIZE_PX,
            CALENDAR_GRID_GRAPH_CELL_GAP_PX,
            CALENDAR_GRID_GRAPH_CELL_GAP_HORIZONTAL_PX,
            darkTheme,
        )
    }

    /**
     * Only re-renders the heatmap from the already-fetched [lastFetchedStats]
     * - no refetch, same in-memory-recompute principle as
     * [onGranularitySelected].
     */
    fun onHeatmapMetricSelected(metric: HeatmapMetric) {
        _heatmapMetric.value = metric
        renderHeatmap()
    }
}
