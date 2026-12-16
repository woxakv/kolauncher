package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.backup.VocabReviewBackup
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabCardStateDto
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabReviewSqliteDataSource
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardDirection
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardState
import io.github.woxakv.koreaderlauncher.domain.model.VocabGrade
import io.github.woxakv.koreaderlauncher.domain.repository.VocabReviewRepository
import javax.inject.Inject

class VocabReviewRepositoryImpl @Inject constructor(
    private val vocabReviewSqliteDataSource: VocabReviewSqliteDataSource,
) : VocabReviewRepository, VocabReviewBackup {

    override suspend fun allStates(): List<VocabCardState> =
        vocabReviewSqliteDataSource.getAllStates().map { it.toDomain() }

    override suspend fun save(states: List<VocabCardState>) = vocabReviewSqliteDataSource.save(
        states.map {
            VocabCardStateDto(
                it.word, it.direction, it.easeFactor, it.intervalDays, it.dueAtEpochSeconds, it.reviewCount,
                it.lapseCount, it.updatedAtEpochSeconds,
            )
        },
    )

    override suspend fun getState(word: String, direction: VocabCardDirection): VocabCardState? =
        vocabReviewSqliteDataSource.getState(word, direction)?.toDomain()

    override suspend fun getDueCardStates(nowEpochSeconds: Long): List<VocabCardState> =
        vocabReviewSqliteDataSource.getDueStates(nowEpochSeconds).map { it.toDomain() }

    override suspend fun grade(
        word: String,
        direction: VocabCardDirection,
        grade: VocabGrade,
    ): VocabCardState = vocabReviewSqliteDataSource
        .applyGrade(word, direction, grade, nowEpochSeconds = System.currentTimeMillis() / MILLIS_PER_SECOND)
        .toDomain()

    /**
     * A row only exists once a card has been reviewed, so anything coming
     * out of the store is by definition no longer new.
     */
    private fun VocabCardStateDto.toDomain() = VocabCardState(
        word = word,
        direction = direction,
        easeFactor = easeFactor,
        intervalDays = intervalDays,
        dueAtEpochSeconds = dueAtEpochSeconds,
        reviewCount = reviewCount,
        lapseCount = lapseCount,
        isNew = false,
        updatedAtEpochSeconds = updatedAtEpochSeconds,
    )

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
