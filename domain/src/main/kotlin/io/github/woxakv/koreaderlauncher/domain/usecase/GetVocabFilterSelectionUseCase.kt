package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository

class GetVocabFilterSelectionUseCase(
    private val repository: VocabFilterRepository,
) {
    suspend operator fun invoke(): VocabFilterSelection? = repository.getSelection()
}
