package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.model.VocabCardDirection
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardState
import io.github.woxakv.koreaderlauncher.domain.model.VocabGrade
import io.github.woxakv.koreaderlauncher.domain.repository.VocabReviewRepository

class GradeVocabCardUseCase(
    private val repository: VocabReviewRepository,
) {
    suspend operator fun invoke(
        word: String,
        direction: VocabCardDirection,
        grade: VocabGrade,
    ): VocabCardState = repository.grade(word, direction, grade)
}
