package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeLauncherSettingsRepository(
    autoOpenKeyboard: Boolean = true,
    gridCellSizeDp: Int = GridSettings.DEFAULT_CELL_SIZE_DP,
) : LauncherSettingsRepository {
    override val autoOpenKeyboard = MutableStateFlow(autoOpenKeyboard)

    override suspend fun setAutoOpenKeyboard(enabled: Boolean) {
        autoOpenKeyboard.value = enabled
    }

    override val openSingleSearchMatch = MutableStateFlow(false)

    override suspend fun setOpenSingleSearchMatch(enabled: Boolean) {
        openSingleSearchMatch.value = enabled
    }

    override val drawerVerticalAlignment = MutableStateFlow(VerticalAlignment.TOP)

    override suspend fun setDrawerVerticalAlignment(alignment: VerticalAlignment) {
        drawerVerticalAlignment.value = alignment
    }

    override val gridCellSizeDp = MutableStateFlow(gridCellSizeDp)

    override suspend fun setGridCellSizeDp(cellSizeDp: Int) {
        gridCellSizeDp.value = GridSettings.coerceCellSize(cellSizeDp)
    }

    override val navBar = MutableStateFlow(NavBarSettings())

    override suspend fun setNavBar(settings: NavBarSettings) {
        navBar.value = settings
    }

    override val pageMarginDp = MutableStateFlow(GridSettings.DEFAULT_PAGE_MARGIN_DP)

    override suspend fun setPageMarginDp(marginDp: Int) {
        pageMarginDp.value = GridSettings.coercePageMargin(marginDp)
    }

    override val learnedHomeGestures = MutableStateFlow(emptySet<HomeGesture>())

    override suspend fun setHomeGestureLearned(gesture: HomeGesture) {
        learnedHomeGestures.value += gesture
    }

    override val drawerIcons = MutableStateFlow(IconPosition.OFF)

    override suspend fun setDrawerIcons(position: IconPosition) {
        drawerIcons.value = position
    }

    override val showStatusBar = MutableStateFlow(false)

    override suspend fun setShowStatusBar(show: Boolean) {
        showStatusBar.value = show
    }

    override val onboardingCompleted = MutableStateFlow(false)

    override suspend fun setOnboardingCompleted() {
        onboardingCompleted.value = true
    }
}
