package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageTarget
import io.github.woxakv.koreaderlauncher.domain.page.StepGridCellSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.page.StepPageSpacingUseCase
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The Page settings: grid cell size, and adding a Launcher widget without going to the Page. */
@HiltViewModel
class PageSettingsViewModel @Inject constructor(
    launcherSettings: LauncherSettingsRepository,
    private val layoutRepository: PageLayoutRepository,
    private val addLauncherWidget: AddLauncherWidgetUseCase,
    private val stepGridCellSize: StepGridCellSizeUseCase,
    private val stepPageSpacing: StepPageSpacingUseCase,
) : ViewModel() {

    val cellSizeDp: StateFlow<Int> = launcherSettings.gridCellSizeDp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GridSettings.DEFAULT_CELL_SIZE_DP)

    val pageSpacing: StateFlow<PageSpacing> = launcherSettings.pageSpacing
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PageSpacing())

    /** Changes External spacing by [steps] of [PageSpacing.STEP_DP]. */
    fun onExternalSpacingStep(steps: Int) {
        viewModelScope.launch { stepPageSpacing.external(steps) }
    }

    /** Changes Gap spacing by [steps] of [PageSpacing.STEP_DP]. */
    fun onGapSpacingStep(steps: Int) {
        viewModelScope.launch { stepPageSpacing.gap(steps) }
    }

    /** Changes the cell size by [steps] of [GridSettings.CELL_SIZE_STEP_DP]. */
    fun onCellSizeStep(steps: Int) {
        viewModelScope.launch { stepGridCellSize(steps) }
    }

    /**
     * Adds [widget] to the first free cell of the current Page, on the grid it was last shown on,
     * then calls [onDone] (once stored, so leaving Settings can't cancel the write).
     */
    fun onAddLauncherWidget(widget: LauncherWidget, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val pageId = layoutRepository.layout.first().currentPage.id
            addLauncherWidget(PageTarget(pageId, grid = null), widget)
            onDone()
        }
    }
}
