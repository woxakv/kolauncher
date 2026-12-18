package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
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

    override val pageSpacing = MutableStateFlow(PageSpacing())

    override suspend fun setPageSpacing(spacing: PageSpacing) {
        pageSpacing.value = spacing
    }

    override val learnedHomeGestures = MutableStateFlow(emptySet<HomeGesture>())

    override suspend fun setHomeGestureLearned(gesture: HomeGesture) {
        learnedHomeGestures.value += gesture
    }

    override val drawerArrangement = MutableStateFlow(Arrangement())
    override val iconPack = MutableStateFlow<String?>(null)
    override suspend fun setIconPack(packageName: String?) { iconPack.value = packageName }
    override val grayscaleIcons = MutableStateFlow(false)
    override suspend fun setGrayscaleIcons(enabled: Boolean) { grayscaleIcons.value = enabled }
    override val librarySort = MutableStateFlow(LibrarySort.LATEST_OPENED)
    override suspend fun setLibrarySort(sort: LibrarySort) { librarySort.value = sort }
    override val libraryGroupBy = MutableStateFlow(GroupBy.NONE)
    override suspend fun setLibraryGroupBy(groupBy: GroupBy) { libraryGroupBy.value = groupBy }

    override suspend fun setDrawerArrangement(arrangement: Arrangement) {
        drawerArrangement.value = arrangement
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
