package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.ItemIdGenerator
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.page.addPage
import io.github.woxakv.koreaderlauncher.domain.page.withCurrentPage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinWidgetUseCaseTest {

    private class InMemoryPageLayoutRepository(initial: PageLayout) : PageLayoutRepository {
        val state = MutableStateFlow(initial)
        override val layout: StateFlow<PageLayout> = state
        override suspend fun update(transform: (PageLayout) -> PageLayout) = state.update(transform)
    }

    private val provider = WidgetProvider("com.example.weather", "com.example.weather.Widget", userSerial = 0)
    private var nextId = 0
    private val host = FakeWidgetHost()

    private fun pinWidget(layout: PageLayout): Pair<PinWidgetUseCase, InMemoryPageLayoutRepository> {
        val repository = InMemoryPageLayoutRepository(layout)
        val addHostedWidget = AddHostedWidgetUseCase(repository, host.asIdReleaser(), ItemIdGenerator { "item-${nextId++}" })
        return PinWidgetUseCase(repository, addHostedWidget, host) to repository
    }

    private val grid = GridSpec(columns = 4, rows = 4, cellSizeDp = 48)

    @Test
    fun `an accepted widget lands on the current Page at the first free cell`() = runTest {
        val twoPages = PageLayout.initial().copy(grid = grid).addPage(id = "p2", name = "Second").withCurrentPage("p2")
        val (pin, repository) = pinWidget(twoPages)
        var acceptedId: Int? = null

        val pinned = pin(provider, minWidthDp = 96, minHeightDp = 48) { id -> acceptedId = id; true }

        assertTrue(pinned)
        val item = repository.state.value.pages.single { it.id == "p2" }.items.single()
        assertEquals(HostedWidget(acceptedId!!, provider), item.widget)
        assertEquals(GridPosition(0, 0), GridPosition(item.col, item.row))
        assertEquals(2, item.spanX)
        assertEquals(setOf(acceptedId), host.allocatedIds())
    }

    @Test
    fun `a refused request frees the widget id and changes nothing`() = runTest {
        val (pin, repository) = pinWidget(PageLayout.initial().copy(grid = grid))

        val pinned = pin(provider, minWidthDp = 48, minHeightDp = 48) { false }

        assertFalse(pinned)
        assertEquals(emptySet<Int>(), host.allocatedIds())
        assertTrue(repository.state.value.currentPage.items.isEmpty())
    }

    @Test
    fun `a widget the Page has no room for frees its id`() = runTest {
        val (pin, _) = pinWidget(PageLayout.initial().copy(grid = GridSpec(columns = 1, rows = 1, cellSizeDp = 48)))
        pin(provider, 48, 48) { true }

        val pinned = pin(provider, 48, 48) { true }

        assertFalse(pinned)
        assertEquals(1, host.allocatedIds().size)
    }
}
