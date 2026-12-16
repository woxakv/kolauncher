package io.github.woxakv.koreaderlauncher.presentation.navigation

import io.github.woxakv.koreaderlauncher.core.error.AppError
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/**
 * Shared grant-state shape for OnboardingUiState and SettingsUiState (deliberate
 * near-duplicate screens - see plan 015's Context & decisions). Replaces what used
 * to be a separate per-target boolean field (one for koreader, one for books).
 */
data class StorageGrantUiState(
    val grants: Map<StorageTarget, Boolean> = emptyMap(),
    val error: AppError? = null,
) {
    /** False only when the KOReader folder is known to be missing; empty grants mean not read yet. */
    fun hasKoreaderFolder(): Boolean = grants[StorageTarget.KOREADER] != false
}
