package io.github.woxakv.koreaderlauncher.presentation.library

import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.library.StackName
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.library.BookStack
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStatus
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

    private class FakeLibrary(
        status: LibraryStatus,
        books: List<LibraryBook> = emptyList(),
    ) : LibraryRepository {
        override val books: Flow<List<LibraryBook>> = MutableStateFlow(books)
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
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = false)), scheduler, settings, search)
        advanceUntilIdle()
        assertEquals(1, scheduler.scans)
    }

    @Test
    fun `an already scanned Library is not scanned again on open`() = runTest {
        val scheduler = CountingScheduler()
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true)), scheduler, settings, search)
        advanceUntilIdle()
        assertEquals(0, scheduler.scans)
    }

    @Test
    fun `without access to the Books folder nothing is scanned`() = runTest {
        val scheduler = CountingScheduler()
        LibraryViewModel(FakeLibrary(LibraryStatus(booksAccess = false, koreaderAccess = true, scanned = false)), scheduler, settings, search)
        advanceUntilIdle()
        assertEquals(0, scheduler.scans)
    }

    private val settings = FakeLauncherSettingsRepository()
    private val search = LibrarySearch()

    private val ready = LibraryStatus(booksAccess = true, koreaderAccess = true, scanned = true)

    private fun book(name: String, folder: List<String> = emptyList(), series: String? = null) = LibraryBook(
        path = "/books/${folder.joinToString("/")}/$name.epub",
        contentUri = "content://$name",
        title = name,
        folder = folder,
        series = series,
    )

    private val books = listOf(
        book("f1", listOf("Fiction")),
        book("s1", listOf("Fiction", "Sci-fi")),
        book("m1", listOf("Magazines")),
        book("loose"),
    )

    private fun TestScope.viewModel(): LibraryViewModel {
        val viewModel = LibraryViewModel(FakeLibrary(ready, books), CountingScheduler(), settings, search)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `the saved Sort and Group by are what the tab opens with, and picking one saves it`() = runTest {
        settings.librarySort.value = LibrarySort.TITLE
        settings.libraryGroupBy.value = GroupBy.FOLDER
        val viewModel = viewModel()

        assertEquals(LibrarySort.TITLE, viewModel.state.value.sort)
        assertEquals(GroupBy.FOLDER, viewModel.state.value.groupBy)

        viewModel.onGroupByChange(GroupBy.NONE)
        viewModel.onSortChange(LibrarySort.RATING)
        advanceUntilIdle()

        assertEquals(GroupBy.NONE, settings.libraryGroupBy.value)
        assertEquals(LibrarySort.RATING, settings.librarySort.value)
        assertEquals(GroupBy.NONE, viewModel.state.value.groupBy)
    }

    @Test
    fun `a Stack opened from a widget leaves the saved Group by alone`() = runTest {
        settings.libraryGroupBy.value = GroupBy.AUTHOR
        val viewModel = viewModel()

        viewModel.onOpenStackFrom(GroupBy.FOLDER, "Fiction")
        advanceUntilIdle()

        assertEquals(GroupBy.FOLDER, viewModel.state.value.groupBy)
        assertEquals(GroupBy.AUTHOR, settings.libraryGroupBy.value)
        // The next visit starts from the saved choice again.
        assertEquals(GroupBy.AUTHOR, viewModel().state.value.groupBy)
    }

    @Test
    fun `the search is still there when the tab is left and opened again`() = runTest {
        val first = viewModel()
        first.onQueryChange("f1")
        advanceUntilIdle()

        val second = viewModel()

        assertEquals("f1", second.state.value.query)
        assertEquals(listOf("f1"), second.state.value.titles())
    }

    private fun LibraryTabState.titles() = books.map { it.displayTitle }

    @Test
    fun `grouped by folder the tab shows Stacks, opening one shows its books and subfolders, and Back climbs one level`() = runTest {
        val viewModel = viewModel()
        assertEquals(emptyList<BookStack>(), viewModel.state.value.stacks)

        viewModel.onGroupByChange(GroupBy.FOLDER)
        advanceUntilIdle()
        assertEquals(
            listOf(StackName.Named("Fiction"), StackName.Named("Magazines"), StackName.Ungrouped(GroupBy.FOLDER)),
            viewModel.state.value.stacks.map { it.name },
        )
        assertEquals(emptyList<String>(), viewModel.state.value.titles())

        viewModel.onOpenStack("Fiction")
        advanceUntilIdle()
        assertEquals(StackName.Named("Fiction"), viewModel.state.value.stackTitle)
        assertEquals(listOf("f1"), viewModel.state.value.titles())
        assertEquals(listOf(StackName.Named("Sci-fi")), viewModel.state.value.stacks.map { it.name })

        viewModel.onOpenStack("Fiction/Sci-fi")
        advanceUntilIdle()
        assertEquals(listOf("s1"), viewModel.state.value.titles())

        assertEquals(true, viewModel.onBack())
        advanceUntilIdle()
        assertEquals(StackName.Named("Fiction"), viewModel.state.value.stackTitle)
        assertEquals(true, viewModel.onBack())
        advanceUntilIdle()
        assertEquals(null, viewModel.state.value.stackTitle)
        assertEquals(false, viewModel.onBack())
    }

    @Test
    fun `a Stack opened from a widget shows inside that Stack, grouped as the widget was`() = runTest {
        val viewModel = viewModel()

        viewModel.onOpenStackFrom(GroupBy.FOLDER, "Magazines")
        advanceUntilIdle()

        assertEquals(GroupBy.FOLDER, viewModel.state.value.groupBy)
        assertEquals(StackName.Named("Magazines"), viewModel.state.value.stackTitle)
        assertEquals(listOf("m1"), viewModel.state.value.titles())
    }

    @Test
    fun `searching while grouped lists the matching books, and changing Group by leaves the open Stack`() = runTest {
        val viewModel = viewModel()
        viewModel.onGroupByChange(GroupBy.FOLDER)
        viewModel.onOpenStack("Fiction")
        viewModel.onQueryChange("m1")
        advanceUntilIdle()
        assertEquals(listOf("m1"), viewModel.state.value.titles())
        assertEquals(emptyList<BookStack>(), viewModel.state.value.stacks)

        viewModel.onQueryChange("")
        viewModel.onGroupByChange(GroupBy.SERIES)
        advanceUntilIdle()
        assertEquals(null, viewModel.state.value.stackTitle)
        assertEquals(listOf(StackName.Ungrouped(GroupBy.SERIES)), viewModel.state.value.stacks.map { it.name })
    }
}
