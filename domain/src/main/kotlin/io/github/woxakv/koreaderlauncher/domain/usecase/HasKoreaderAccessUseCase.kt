package io.github.woxakv.koreaderlauncher.domain.usecase

import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/** The koreader folder grant is required; the Books grant is optional (cover art only). */
class HasKoreaderAccessUseCase(
    private val repository: StorageAccessRepository,
) {
    suspend operator fun invoke(): Boolean = repository.hasAccess(StorageTarget.KOREADER)
}
