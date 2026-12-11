package io.github.woxakv.koreaderlauncher.domain.repository

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.model.DailyReadingStat

interface ReadingStatsRepository {
    suspend fun getDailyStats(days: Int, forceRefresh: Boolean = false): Try<List<DailyReadingStat>>
}
