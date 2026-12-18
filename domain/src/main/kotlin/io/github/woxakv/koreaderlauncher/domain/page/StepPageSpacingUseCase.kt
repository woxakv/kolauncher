package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.first

/** The −/+ buttons for the Pages' External and Gap spacing. */
class StepPageSpacingUseCase(private val settings: LauncherSettingsRepository) {
    /** Changes External spacing (all four sides) by [steps] of [PageSpacing.STEP_DP]; it stays within range. */
    suspend fun external(steps: Int) {
        val current = settings.pageSpacing.first()
        settings.setPageSpacing(current.withExternal(current.externalHorizontalDp + steps * PageSpacing.STEP_DP))
    }

    suspend fun gap(steps: Int) {
        val current = settings.pageSpacing.first()
        settings.setPageSpacing(current.withGap(current.gapDp + steps * PageSpacing.STEP_DP))
    }
}
