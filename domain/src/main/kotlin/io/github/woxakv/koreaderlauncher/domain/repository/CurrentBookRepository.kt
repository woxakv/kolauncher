package io.github.woxakv.koreaderlauncher.domain.repository

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.model.CurrentBook

interface CurrentBookRepository {
    suspend fun getCurrentBook(forceRefresh: Boolean = false): Try<CurrentBook>
}
