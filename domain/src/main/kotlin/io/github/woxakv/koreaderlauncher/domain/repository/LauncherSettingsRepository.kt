package io.github.woxakv.koreaderlauncher.domain.repository

import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import kotlinx.coroutines.flow.Flow

/**
 * How the launcher behaves: the drawer keyboard, the grid and the status bar. How it looks is in
 * AppearanceSettingsRepository; Reading source grants are elsewhere.
 */
interface LauncherSettingsRepository {
    /** Whether opening the app drawer focuses search and shows the keyboard. Defaults to true. */
    val autoOpenKeyboard: Flow<Boolean>

    suspend fun setAutoOpenKeyboard(enabled: Boolean)

    /** Whether the app drawer shows app icons, and on which side. Defaults to off. */
    val drawerIcons: Flow<IconPosition>

    suspend fun setDrawerIcons(position: IconPosition)

    /**
     * Whether the app drawer launches the app at once when its search leaves exactly one. Defaults
     * to false.
     */
    val openSingleSearchMatch: Flow<Boolean>

    suspend fun setOpenSingleSearchMatch(enabled: Boolean)

    /** Where the app drawer's list sits down the screen. Defaults to the top. */
    val drawerVerticalAlignment: Flow<VerticalAlignment>

    suspend fun setDrawerVerticalAlignment(alignment: VerticalAlignment)

    /**
     * The Page grid's cell size in dp, within GridSettings' range. Defaults to
     * GridSettings.DEFAULT_CELL_SIZE_DP.
     */
    val gridCellSizeDp: Flow<Int>

    suspend fun setGridCellSizeDp(cellSizeDp: Int)

    /**
     * The Page's side margins in dp, within GridSettings' range. Defaults to
     * GridSettings.DEFAULT_PAGE_MARGIN_DP.
     */
    val pageMarginDp: Flow<Int>

    suspend fun setPageMarginDp(marginDp: Int)

    /** The bottom navigation bar's tabs, their order and names, and whether Home shows it. */
    val navBar: Flow<NavBarSettings>

    suspend fun setNavBar(settings: NavBarSettings)

    /** The home screen gestures the user has done at least once. */
    val learnedHomeGestures: Flow<Set<HomeGesture>>

    suspend fun setHomeGestureLearned(gesture: HomeGesture)

    /** Whether the system status bar shows over the launcher. Defaults to false (hidden). */
    val showStatusBar: Flow<Boolean>

    suspend fun setShowStatusBar(show: Boolean)

    /** Whether the user has finished onboarding once. Defaults to false; never goes back. */
    val onboardingCompleted: Flow<Boolean>

    suspend fun setOnboardingCompleted()
}
