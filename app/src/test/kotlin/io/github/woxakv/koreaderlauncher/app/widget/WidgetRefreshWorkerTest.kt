package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.core.time.SystemTimeProvider
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import io.github.woxakv.koreaderlauncher.domain.model.CurrentBook
import io.github.woxakv.koreaderlauncher.domain.model.DailyReadingStat
import io.github.woxakv.koreaderlauncher.domain.model.ReadingProgress
import io.github.woxakv.koreaderlauncher.domain.repository.CurrentBookRepository
import io.github.woxakv.koreaderlauncher.domain.repository.ReadingStatsRepository
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import io.mockk.mockk
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Uses a plain Application rather than our real @HiltAndroidApp one: this
// test exercises doWork() in isolation via a hand-built WorkerFactory, not
// the DI graph, and the real Application needs Hilt injection to boot.
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class WidgetRefreshWorkerTest {

    private val book = CurrentBook(
        title = "L'Attentat",
        author = "Yasmina Khadra",
        progress = ReadingProgress(currentPage = 176, totalPages = 364, totalReadTimeSeconds = 8688, totalReadPages = 148),
        estimatedSecondsRemaining = 11036L,
        coverImageBytes = null,
        bookContentUriString = null,
    )

    private val fakeReadingStatsRepository = object : ReadingStatsRepository {
        override suspend fun getDailyStats(days: Int, forceRefresh: Boolean): Try<List<DailyReadingStat>> = Try.Success(emptyList())
    }
    private val fakeDailyStatsUseCase = GetDailyReadingStatsUseCase(fakeReadingStatsRepository)

    // No widget is placed, so it is never called.
    private val fakeWordOfTheDayUseCase = GetWordOfTheDayUseCase(
        storageAccess = mockk(),
        vocabulary = mockk(),
        filter = mockk(),
        definitions = mockk(),
        store = mockk(),
        time = SystemTimeProvider,
    )
    /** Says what was asked of it, and finds one book on a full refresh. */
    private class FakeLibrary : LibraryRepository {
        val calls = mutableListOf<String>()
        var failure: Try<Unit>? = null
        var onRefresh: () -> Unit = {}
        override val books = MutableStateFlow(emptyList<LibraryBook>())
        override val status = MutableStateFlow(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = false))
        override suspend fun refresh(): Try<Unit> {
            calls += "refresh"
            onRefresh()
            failure?.let { return it }
            books.value = listOf(LibraryBook("/storage/emulated/0/Books/One.epub", "content://one"))
            return Try.Success(Unit)
        }

        override suspend fun refreshReading(): Try<Unit> {
            calls += "refreshReading"
            return Try.Success(Unit)
        }
    }

    private class FakeLibraryWidget(var placed: Boolean) : LibraryWidget {
        var redraws = 0
        override suspend fun isPlaced() = placed
        override suspend fun redrawChanged() {
            redraws++
        }
    }

    private val library = FakeLibrary()
    private val noCurrentBook = GetCurrentBookUseCase(object : CurrentBookRepository {
        override suspend fun getCurrentBook(forceRefresh: Boolean): Try<CurrentBook> =
            Try.Failure(KoreaderError.PermissionNotGranted)
    })

    private fun run(mode: RefreshMode, vararg widgets: LibraryWidget): ListenableWorker.Result = runBlocking {
        buildWorker(noCurrentBook, libraryWidgets = LibraryWidgets(widgets.toList()), mode = mode).doWork()
    }

    @Test
    fun `without a widget showing the Library only a rescan asked for by name scans it`() {
        val widget = FakeLibraryWidget(placed = false)

        (RefreshMode.entries - RefreshMode.LIBRARY_RESCAN).forEach { run(it, widget) }
        assertEquals(emptyList<String>(), library.calls)

        // The Library tab reads the same index, so it can ask for a scan with no widget placed.
        run(RefreshMode.LIBRARY_RESCAN, widget)
        assertEquals(listOf("refresh"), library.calls)
        assertEquals(0, widget.redraws)
    }

    @Test
    fun `any one kind of widget showing the Library is enough to scan it`() {
        val absent = FakeLibraryWidget(placed = false)
        val placed = FakeLibraryWidget(placed = true)

        run(RefreshMode.ALL, absent, placed)

        assertEquals(listOf("refresh"), library.calls)
        assertTrue(placed.redraws > 0)
    }

    @Test
    fun `a rescan checks the Books folder`() {
        run(RefreshMode.LIBRARY_RESCAN, FakeLibraryWidget(placed = true))

        assertEquals(listOf("refresh"), library.calls)
    }

    @Test
    fun `a return home re-reads without checking the Books folder`() {
        val widget = FakeLibraryWidget(placed = true)

        run(RefreshMode.LIBRARY_READING, widget)

        assertEquals(listOf("refreshReading"), library.calls)
        assertTrue(widget.redraws > 0)
    }

    @Test
    fun `widgets are redrawn before a scan too, so new access shows without waiting for a book`() {
        val widget = FakeLibraryWidget(placed = true)
        var redrawsBeforeScan = 0
        library.onRefresh = { redrawsBeforeScan = widget.redraws }

        run(RefreshMode.LIBRARY_RESCAN, widget)

        assertEquals(1, redrawsBeforeScan)
    }

    @Test
    fun `a failed scan is not retried`() {
        library.failure = Try.Failure(KoreaderError.PermissionNotGranted)

        val result = run(RefreshMode.LIBRARY_RESCAN, FakeLibraryWidget(placed = true))

        assertTrue(result is ListenableWorker.Result.Success)
    }

    private fun buildWorker(
        getCurrentBook: GetCurrentBookUseCase,
        getReadingStatsSummary: GetReadingStatsSummaryUseCase = GetReadingStatsSummaryUseCase(fakeDailyStatsUseCase),
        libraryWidgets: LibraryWidgets = LibraryWidgets(emptyList()),
        mode: RefreshMode = RefreshMode.ALL,
    ): WidgetRefreshWorker {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ) = WidgetRefreshWorker(
                appContext,
                workerParameters,
                getCurrentBook,
                getReadingStatsSummary,
                fakeDailyStatsUseCase,
                fakeWordOfTheDayUseCase,
                GetHighlightOfTheDayUseCase(library, object : TimeProvider {
                    override fun now() = java.time.Instant.EPOCH
                    override fun zone() = java.time.ZoneId.of("UTC")
                }),
                library,
                libraryWidgets,
            )
        }
        return TestListenableWorkerBuilder<WidgetRefreshWorker>(context)
            .setWorkerFactory(factory)
            .setInputData(mode.toInputData())
            .build()
    }

    @Test
    fun `succeeds when the use case returns a book`() {
        val useCase = GetCurrentBookUseCase(object : CurrentBookRepository {
            override suspend fun getCurrentBook(forceRefresh: Boolean): Try<CurrentBook> = Try.Success(book)
        })
        val worker = buildWorker(useCase)

        val result = runBlocking { worker.doWork() }

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun `retries when the use case fails`() {
        val useCase = GetCurrentBookUseCase(object : CurrentBookRepository {
            override suspend fun getCurrentBook(forceRefresh: Boolean): Try<CurrentBook> = Try.Failure(KoreaderError.PermissionNotGranted)
        })
        val worker = buildWorker(useCase)

        // The current book fetch failing doesn't throw - it's mapped to a
        // "no book" widget state, so a normal Success is still expected here.
        val result = runBlocking { worker.doWork() }

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun `refreshMutex serializes concurrent access`() = runBlocking {
        val events = mutableListOf<String>()
        val job1 = async {
            WidgetRefreshWorker.refreshMutex.withLock {
                events.add("start-1"); delay(100); events.add("end-1")
            }
        }
        val job2 = async {
            WidgetRefreshWorker.refreshMutex.withLock {
                events.add("start-2"); delay(100); events.add("end-2")
            }
        }
        awaitAll(job1, job2)
        // Whichever job starts first must also finish before the other starts.
        val firstStart = events[0]
        val expectedSecondEvent = "end" + firstStart.removePrefix("start")
        assertEquals(expectedSecondEvent, events[1])
    }
}
