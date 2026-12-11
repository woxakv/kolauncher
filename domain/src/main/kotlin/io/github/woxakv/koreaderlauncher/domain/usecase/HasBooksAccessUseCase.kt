package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

class HasBooksAccessUseCase(
    private val repository: StorageAccessRepository,
) {
    suspend operator fun invoke(): Boolean = repository.hasAccess(StorageTarget.BOOKS)
}
