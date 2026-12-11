package io.github.woxakv.koreaderlauncher.presentation.navigation

import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeKoreaderAccessUseCase

/**
 * The grant-dispatch logic shared by OnboardingViewModel and SettingsViewModel - which
 * Grant/Has use case to call for a given [StorageTarget]. This is the one piece of
 * genuinely identical logic between the two ViewModels; what happens around a grant
 * (navigating away, scheduling periodic widget refresh, etc.) differs per screen and
 * stays in each ViewModel, not here.
 */
class StorageGrantCoordinator(
    private val hasKoreaderAccess: HasKoreaderAccessUseCase,
    private val grantKoreaderAccess: GrantKoreaderAccessUseCase,
    private val revokeKoreaderAccess: RevokeKoreaderAccessUseCase,
    private val hasBooksAccess: HasBooksAccessUseCase,
    private val grantBooksAccess: GrantBooksAccessUseCase,
    private val revokeBooksAccess: RevokeBooksAccessUseCase,
) {
    suspend fun currentGrants(): Map<StorageTarget, Boolean> = mapOf(
        StorageTarget.KOREADER to hasKoreaderAccess(),
        StorageTarget.BOOKS to hasBooksAccess(),
    )

    suspend fun grant(target: StorageTarget, treeUriString: String): Try<Unit> = when (target) {
        StorageTarget.KOREADER -> grantKoreaderAccess(treeUriString)
        StorageTarget.BOOKS -> grantBooksAccess(treeUriString)
    }

    suspend fun revoke(target: StorageTarget) {
        when (target) {
            StorageTarget.KOREADER -> revokeKoreaderAccess()
            StorageTarget.BOOKS -> revokeBooksAccess()
        }
    }
}
