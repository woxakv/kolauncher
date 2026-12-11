package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository

class GetVocabLanguageOptionsUseCase(
    private val repository: VocabDefinitionRepository,
) {
    suspend operator fun invoke(): Try<List<String>> = repository.getAvailableLanguages()
}
