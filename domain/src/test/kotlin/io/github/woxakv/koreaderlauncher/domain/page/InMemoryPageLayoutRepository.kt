package io.github.woxakv.koreaderlauncher.domain.page

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class InMemoryPageLayoutRepository(initial: PageLayout = PageLayout.initial()) : PageLayoutRepository {
    val state = MutableStateFlow(initial)
    override val layout: StateFlow<PageLayout> = state
    override suspend fun update(transform: (PageLayout) -> PageLayout) = state.update(transform)
}
