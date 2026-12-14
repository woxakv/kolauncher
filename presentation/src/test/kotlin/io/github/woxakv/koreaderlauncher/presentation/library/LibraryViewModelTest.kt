package io.github.woxakv.koreaderlauncher.presentation.library

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private class FakeLibrary(status: LibraryStatus) : LibraryRepository {
        override val books: Flow<List<LibraryBook>> = MutableStateFlow(emptyList())
        override val status: Flow<LibraryStatus> = MutableStateFlow(status)
        override suspend fun refresh(): Try<Unit> = Try.Success(Unit)
        override suspend fun refreshReading(): Try<Unit> = Try.Success(Unit)
    }

    private class CountingScheduler : WidgetRefreshScheduler {
        var scans = 0
        override fun schedulePeriodicRefresh() = Unit
        override fun requestImmediateRefresh() = Unit
        override fun refreshWordOfTheDay() = Unit
        override fun requestLibraryScan() {
            scans++
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `opening the Library before its first scan starts one, with no widget placed`() = runTest {
        val scheduler = CountingScheduler()
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = false)), scheduler)
        advanceUntilIdle()
        assertEquals(1, scheduler.scans)
    }

    @Test
    fun `an already scanned Library is not scanned again on open`() = runTest {
        val scheduler = CountingScheduler()
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true)), scheduler)
        advanceUntilIdle()
        assertEquals(0, scheduler.scans)
    }

    @Test
    fun `without access to the Books folder nothing is scanned`() = runTest {
        val scheduler = CountingScheduler()
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = false, koreaderAccess = true, scanned = false)), scheduler)
        advanceUntilIdle()
        assertEquals(0, scheduler.scans)
    }
}
