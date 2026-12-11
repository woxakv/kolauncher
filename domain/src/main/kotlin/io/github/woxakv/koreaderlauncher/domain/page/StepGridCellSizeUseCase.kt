package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.first

/** The −/+ buttons for the grid cell size: changes it by whole steps, within range. */
class StepGridCellSizeUseCase(private val settings: LauncherSettingsRepository) {
    /** Changes the cell size by [steps] of [GridSettings.CELL_SIZE_STEP_DP]; the store clamps it. */
    suspend operator fun invoke(steps: Int) {
        val current = settings.gridCellSizeDp.first()
        settings.setGridCellSizeDp(current + steps * GridSettings.CELL_SIZE_STEP_DP)
    }
}
