package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.model.DailyReadingStat
import io.github.woxakv.koreaderlauncher.domain.repository.ReadingStatsRepository

class GetDailyReadingStatsUseCase(
    private val repository: ReadingStatsRepository,
) {
    suspend operator fun invoke(days: Int, forceRefresh: Boolean = false): Try<List<DailyReadingStat>> =
        repository.getDailyStats(days, forceRefresh)
}
