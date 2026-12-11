package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

class RevokeBooksAccessUseCase(
    private val repository: StorageAccessRepository,
) {
    suspend operator fun invoke() = repository.revokeAccess(StorageTarget.BOOKS)
}
