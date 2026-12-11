package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.first

/** The −/+ buttons for the Page's side margins. */
class StepPageMarginUseCase(private val settings: LauncherSettingsRepository) {
    /** Changes the margin by [steps] of [GridSettings.PAGE_MARGIN_STEP_DP]; the store clamps it. */
    suspend operator fun invoke(steps: Int) {
        val current = settings.pageMarginDp.first()
        settings.setPageMarginDp(current + steps * GridSettings.PAGE_MARGIN_STEP_DP)
    }
}
