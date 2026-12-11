package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/** In-memory grants, so grant and revoke round-trip the way the real repository does. */
class FakeStorageAccessRepository(
    vararg granted: StorageTarget,
) : StorageAccessRepository {
    private val grants = granted.associateWith { "content://tree/${it.name}" }.toMutableMap()

    override suspend fun hasAccess(target: StorageTarget): Boolean = target in grants

    override suspend fun grantAccess(target: StorageTarget, treeUriString: String): Try<Unit> {
        grants[target] = treeUriString
        return Try.Success(Unit)
    }

    override suspend fun grantedTreeUriString(target: StorageTarget): String? = grants[target]

    override suspend fun revokeAccess(target: StorageTarget) {
        grants.remove(target)
    }
}
