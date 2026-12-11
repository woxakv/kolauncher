package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

class RevokeKoreaderAccessUseCase(
    private val repository: StorageAccessRepository,
) {
    suspend operator fun invoke() = repository.revokeAccess(StorageTarget.KOREADER)
}
