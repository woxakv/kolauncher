package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPagePresetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.MovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RemovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RenamePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.presentation.page.FakePageLayoutRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class PagesSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val clock = PageItem(id = "clock", col = 0, row = 0, spanX = 2, spanY = 2, widget = LauncherWidget.Clock())
    private val layoutRepository = FakePageLayoutRepository(
        PageLayout(
            pages = listOf(
                Page(id = "home", name = "Home", items = listOf(clock)),
                Page(id = "reading", name = "Reading"),
            ),
            currentPageId = "reading",
        ),
    )
    private val released = mutableListOf<List<Int>>()
    private var nextId = 0

    private val releaser = HostedWidgetIdReleaser { released += it }

    private fun TestScope.viewModel() = PagesSettingsViewModel(
        layoutRepository = layoutRepository,
        addPage = AddPageUseCase(layoutRepository, { "page-${nextId++}" }),
        addPagePreset = AddPagePresetUseCase(
            layoutRepository,
            { "preset-${nextId++}" },
            AddLauncherWidgetUseCase(layoutRepository) { "item-${nextId++}" },
        ),
        removePage = RemovePageUseCase(layoutRepository, releaser),
        renamePage = RenamePageUseCase(layoutRepository),
        movePage = MovePageUseCase(layoutRepository),
    ).also { vm ->
        backgroundScope.launch { vm.pages.collect {} }
        advanceUntilIdle()
    }

    private fun PagesSettingsViewModel.names() = pages.value.map { it.name }

    @Test
    fun `lists every Page in order, with its widget count and which one is current`() = runTest {
        val viewModel = viewModel()

        assertEquals(
            listOf(
                PageRow(id = "home", name = "Home", widgetCount = 1, isCurrent = false),
                PageRow(id = "reading", name = "Reading", widgetCount = 0, isCurrent = true),
            ),
            viewModel.pages.value,
        )
    }

    @Test
    fun `adding a Page puts an empty one at the end`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddPage()
        advanceUntilIdle()

        assertEquals(listOf("Home", "Reading", "Page 3"), viewModel.names())
        assertEquals(0, viewModel.pages.value.last().widgetCount)
    }

    @Test
    fun `renaming a Page`() = runTest {
        val viewModel = viewModel()

        viewModel.onRenamePage("home", "Start")
        advanceUntilIdle()

        assertEquals(listOf("Start", "Reading"), viewModel.names())
    }

    @Test
    fun `moving a Page down then back up`() = runTest {
        val viewModel = viewModel()

        viewModel.onMovePage("home", by = +1)
        advanceUntilIdle()
        assertEquals(listOf("Reading", "Home"), viewModel.names())

        viewModel.onMovePage("home", by = -1)
        advanceUntilIdle()
        assertEquals(listOf("Home", "Reading"), viewModel.names())
    }

    @Test
    fun `removing a Page drops it with its widgets, and the current Page moves to a neighbour`() = runTest {
        val viewModel = viewModel()

        viewModel.onRemovePage("reading")
        advanceUntilIdle()

        assertEquals(listOf(PageRow(id = "home", name = "Home", widgetCount = 1, isCurrent = true)), viewModel.pages.value)
        assertEquals("home", layoutRepository.layout.value.currentPage.id)
    }

    @Test
    fun `the only Page is never removed`() = runTest {
        val viewModel = viewModel()

        viewModel.onRemovePage("reading")
        viewModel.onRemovePage("home")
        advanceUntilIdle()

        assertEquals(listOf("Home"), viewModel.names())
        assertEquals(emptyList<List<Int>>(), released)
    }
}
