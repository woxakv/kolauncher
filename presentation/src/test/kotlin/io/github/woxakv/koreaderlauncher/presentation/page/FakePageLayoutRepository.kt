package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakePageLayoutRepository(initial: PageLayout = PageLayout.initial()) : PageLayoutRepository {
    override val layout = MutableStateFlow(initial)
    override suspend fun update(transform: (PageLayout) -> PageLayout) = layout.update(transform)
}
