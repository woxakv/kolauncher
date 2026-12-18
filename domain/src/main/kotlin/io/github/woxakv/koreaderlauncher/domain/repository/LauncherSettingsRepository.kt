package io.github.woxakv.koreaderlauncher.domain.repository

import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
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

    /** How the app drawer lays out its apps. Defaults to a List without icons. */
    val drawerArrangement: Flow<Arrangement>

    suspend fun setDrawerArrangement(arrangement: Arrangement)

    /**
     * The package name of the Icon pack that draws app icons, or null for the apps' own. It stays
     * set while that pack is uninstalled.
     */
    val iconPack: Flow<String?>

    suspend fun setIconPack(packageName: String?)

    /** Whether every app icon is drawn in grays, from an Icon pack or not. Defaults to false. */
    val grayscaleIcons: Flow<Boolean>

    suspend fun setGrayscaleIcons(enabled: Boolean)

    /** How the Library tab orders its books. Defaults to the latest opened. */
    val librarySort: Flow<LibrarySort>

    suspend fun setLibrarySort(sort: LibrarySort)

    /** How the Library tab gathers books into Stacks. Defaults to None. */
    val libraryGroupBy: Flow<GroupBy>

    suspend fun setLibraryGroupBy(groupBy: GroupBy)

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
     * The global External and Gap spacing of the Pages. An install that had Side margins before this
     * keeps 0 above and below until External is first changed; a new install gets it on all sides
     * when onboarding completes.
     */
    val pageSpacing: Flow<PageSpacing>

    suspend fun setPageSpacing(spacing: PageSpacing)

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
