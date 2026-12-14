package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "WidgetRefreshWorker"

@HiltWorker
class WidgetRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val getCurrentBook: GetCurrentBookUseCase,
    private val getReadingStatsSummary: GetReadingStatsSummaryUseCase,
    private val getDailyReadingStats: GetDailyReadingStatsUseCase,
    private val getWordOfTheDay: GetWordOfTheDayUseCase,
    private val getHighlightOfTheDay: GetHighlightOfTheDayUseCase,
    private val library: LibraryRepository,
    private val libraryWidgets: LibraryWidgets,
) : CoroutineWorker(context, params) {

    companion object {
        internal val refreshMutex = Mutex()
    }

    override suspend fun doWork(): Result = when (RefreshMode.from(inputData)) {
        RefreshMode.ALL -> {
            val result = refreshMutex.withLock { refreshReadingWidgets() }
            // Last, and outside the mutex: a long Library scan must not hold up the other widgets.
            val libraryResult = refreshLibraryWidgets(library::refresh)
            if (result == Result.success()) libraryResult else result
        }
        // The Library tab reads the same index, so a rescan asked for by name runs with no widget placed.
        RefreshMode.LIBRARY_RESCAN -> refreshLibraryWidgets(library::refresh, scanWithoutWidgets = true)
        // A return home has already reset the Bookshelves, before this was queued.
        RefreshMode.LIBRARY_READING -> refreshLibraryWidgets(library::refreshReading, resetBookshelves = false)
        RefreshMode.WORD_OF_THE_DAY -> refreshMutex.withLock {
            retryingOnFailure { refreshWordOfTheDayWidgets() }
        }
    }

    /**
     * The Library is only read while a widget shows it. Widgets are redrawn as books are found, and a
     * failed refresh keeps the books shown.
     */
    private suspend fun refreshLibraryWidgets(
        refresh: suspend () -> Try<Unit>,
        resetBookshelves: Boolean = true,
        scanWithoutWidgets: Boolean = false,
    ): Result = try {
        // A refresh brings every Bookshelf back to its first set, once, not on each redraw below.
        if (resetBookshelves) BookshelfSets.reset()
        val placed = libraryWidgets.anyPlaced()
        if (placed || scanWithoutWidgets) {
            // Access may have come or gone, which should show before any book is found.
            if (placed) libraryWidgets.redrawChanged()
            coroutineScope {
                // A widget with no live Glance session only shows new books if it is asked to.
                val progress = launch {
                    if (!placed) return@launch
                    library.books.drop(1).conflate().collect {
                        runCatching { libraryWidgets.redrawChanged() }
                            .onFailure { Log.w(TAG, "Redraw during a Library refresh failed", it) }
                    }
                }
                val outcome = try {
                    refresh()
                } finally {
                    progress.cancelAndJoin()
                }
                if (outcome is Try.Failure) Log.w(TAG, "Library refresh failed: ${outcome.error.message}")
            }
            if (placed) libraryWidgets.redrawChanged()
        }
        Result.success()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (t: Throwable) {
        Log.e(TAG, "Library widget refresh failed, will retry", t)
        Result.retry()
    }

    private suspend fun refreshWordOfTheDayWidgets() {
        val wordOfTheDay = WordOfTheDayGlanceWidget(getWordOfTheDay)
        placedGlanceIds(applicationContext, WordOfTheDayWidgetReceiver::class.java)
            .forEach { id -> wordOfTheDay.refresh(applicationContext, id) }
        val highlight = HighlightOfTheDayGlanceWidget(getHighlightOfTheDay)
        placedGlanceIds(applicationContext, HighlightOfTheDayWidgetReceiver::class.java)
            .forEach { id -> highlight.refresh(applicationContext, id) }
    }

    private suspend fun retryingOnFailure(refresh: suspend () -> Unit): Result = try {
        refresh()
        Result.success()
    } catch (t: Throwable) {
        Log.e(TAG, "Widget refresh failed, will retry", t)
        Result.retry()
    }

    private suspend fun refreshReadingWidgets(): Result =
        retryingOnFailure {
            val currentlyReading = CurrentlyReadingGlanceWidget(getCurrentBook)
            placedGlanceIds(applicationContext, CurrentlyReadingWidgetReceiver::class.java)
                .forEach { id -> currentlyReading.update(applicationContext, id) }

            val currentCover = CurrentCoverGlanceWidget(getCurrentBook)
            placedGlanceIds(applicationContext, CurrentCoverWidgetReceiver::class.java)
                .forEach { id -> currentCover.update(applicationContext, id) }

            val stats = StatsGlanceWidget(getReadingStatsSummary, getDailyReadingStats)
            placedGlanceIds(applicationContext, StatsWidgetReceiver::class.java)
                .forEach { id -> stats.update(applicationContext, id) }

            val calendarGridGraph = CalendarGridGraphGlanceWidget(getDailyReadingStats)
            placedGlanceIds(applicationContext, CalendarGridGraphWidgetReceiver::class.java)
                .forEach { id -> calendarGridGraph.update(applicationContext, id) }

            refreshWordOfTheDayWidgets()
        }
}
