package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.data.local.datastore.PageLayoutLocalDataSource
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PageLayoutRepositoryImpl @Inject constructor(
    private val localDataSource: PageLayoutLocalDataSource,
) : PageLayoutRepository {

    override val layout: Flow<PageLayout> get() = localDataSource.layout

    override suspend fun update(transform: (PageLayout) -> PageLayout) = localDataSource.update(transform)
}
