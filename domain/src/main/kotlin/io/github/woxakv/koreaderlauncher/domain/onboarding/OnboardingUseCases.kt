package io.github.woxakv.koreaderlauncher.domain.onboarding

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import kotlinx.coroutines.flow.first

/**
 * Whether the app opens on onboarding: only on the very first launch. Once it is done, the Page is
 * always where the app opens, even if the KOReader grant is lost later (Settings and the Reading
 * widgets ask for it again instead).
 */
class ShouldShowOnboardingUseCase(
    private val settings: LauncherSettingsRepository,
    private val hasKoreaderAccess: HasKoreaderAccessUseCase,
) {
    /** An install granted KOReader access before completion was remembered counts as onboarded. */
    suspend operator fun invoke(): Boolean =
        !settings.onboardingCompleted.first() && !hasKoreaderAccess()
}

/** Remembers that onboarding is done, so it never shows again. */
class CompleteOnboardingUseCase(private val settings: LauncherSettingsRepository) {
    suspend operator fun invoke() = settings.setOnboardingCompleted()
}
