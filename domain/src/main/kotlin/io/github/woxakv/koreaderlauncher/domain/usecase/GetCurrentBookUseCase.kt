package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.model.CurrentBook
import io.github.woxakv.koreaderlauncher.domain.repository.CurrentBookRepository

class GetCurrentBookUseCase(
    private val repository: CurrentBookRepository,
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Try<CurrentBook> =
        repository.getCurrentBook(forceRefresh)
}
