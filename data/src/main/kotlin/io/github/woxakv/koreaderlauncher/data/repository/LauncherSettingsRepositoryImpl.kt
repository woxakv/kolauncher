package io.github.woxakv.koreaderlauncher.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Stored in the app's shared DataStore<Preferences>, alongside the storage grants. */
@Singleton
class LauncherSettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : LauncherSettingsRepository {

    private val autoOpenKeyboardKey = booleanPreferencesKey("auto_open_keyboard")

    override val autoOpenKeyboard: Flow<Boolean> =
        dataStore.data.map { it[autoOpenKeyboardKey] ?: true }.distinctUntilChanged()

    override suspend fun setAutoOpenKeyboard(enabled: Boolean) {
        dataStore.edit { it[autoOpenKeyboardKey] = enabled }
    }

    // The icons key predates Arrangements, so a drawer saved before them reads back as a List.
    private val drawerIconsKey = stringPreferencesKey("drawer_icons")
    private val drawerArrangementKey = stringPreferencesKey("drawer_arrangement")
    private val drawerGridLabelsKey = booleanPreferencesKey("drawer_grid_labels")
    private val drawerColumnsKey = intPreferencesKey("drawer_columns")
    private val drawerIconSizeKey = stringPreferencesKey("drawer_icon_size")

    override val drawerArrangement: Flow<Arrangement> = dataStore.data
        .map { prefs ->
            Arrangement(
                kind = ArrangementKind.entries.firstOrNull { it.name == prefs[drawerArrangementKey] } ?: ArrangementKind.LIST,
                icons = IconPosition.entries.firstOrNull { it.name == prefs[drawerIconsKey] } ?: IconPosition.OFF,
                gridLabels = prefs[drawerGridLabelsKey] ?: true,
                columns = Arrangement.coerceColumns(prefs[drawerColumnsKey] ?: Arrangement.DEFAULT_COLUMNS),
                size = IconSize.entries.firstOrNull { it.name == prefs[drawerIconSizeKey] },
            )
        }
        .distinctUntilChanged()

    override suspend fun setDrawerArrangement(arrangement: Arrangement) {
        dataStore.edit {
            it[drawerArrangementKey] = arrangement.kind.name
            it[drawerIconsKey] = arrangement.icons.name
            it[drawerGridLabelsKey] = arrangement.gridLabels
            it[drawerColumnsKey] = arrangement.columns
            val size = arrangement.size
            if (size == null) it.remove(drawerIconSizeKey) else it[drawerIconSizeKey] = size.name
        }
    }

    private val iconPackKey = stringPreferencesKey("icon_pack")

    override val iconPack: Flow<String?> = dataStore.data.map { it[iconPackKey] }.distinctUntilChanged()

    override suspend fun setIconPack(packageName: String?) {
        dataStore.edit { if (packageName == null) it.remove(iconPackKey) else it[iconPackKey] = packageName }
    }

    private val grayscaleIconsKey = booleanPreferencesKey("grayscale_icons")

    override val grayscaleIcons: Flow<Boolean> =
        dataStore.data.map { it[grayscaleIconsKey] ?: false }.distinctUntilChanged()

    override suspend fun setGrayscaleIcons(enabled: Boolean) {
        dataStore.edit { it[grayscaleIconsKey] = enabled }
    }

    private val librarySortKey = stringPreferencesKey("library_sort")

    override val librarySort: Flow<LibrarySort> = dataStore.data
        .map { prefs -> LibrarySort.entries.firstOrNull { it.name == prefs[librarySortKey] } ?: LibrarySort.LATEST_OPENED }
        .distinctUntilChanged()

    override suspend fun setLibrarySort(sort: LibrarySort) {
        dataStore.edit { it[librarySortKey] = sort.name }
    }

    private val libraryGroupByKey = stringPreferencesKey("library_group_by")

    override val libraryGroupBy: Flow<GroupBy> = dataStore.data
        .map { prefs -> GroupBy.entries.firstOrNull { it.name == prefs[libraryGroupByKey] } ?: GroupBy.NONE }
        .distinctUntilChanged()

    override suspend fun setLibraryGroupBy(groupBy: GroupBy) {
        dataStore.edit { it[libraryGroupByKey] = groupBy.name }
    }

    private val openSingleSearchMatchKey = booleanPreferencesKey("drawer_open_single_search_match")

    override val openSingleSearchMatch: Flow<Boolean> =
        dataStore.data.map { it[openSingleSearchMatchKey] ?: false }.distinctUntilChanged()

    override suspend fun setOpenSingleSearchMatch(enabled: Boolean) {
        dataStore.edit { it[openSingleSearchMatchKey] = enabled }
    }

    private val drawerVerticalAlignmentKey = stringPreferencesKey("drawer_vertical_alignment")

    override val drawerVerticalAlignment: Flow<VerticalAlignment> = dataStore.data
        .map { prefs ->
            VerticalAlignment.entries.firstOrNull { it.name == prefs[drawerVerticalAlignmentKey] }
                ?: VerticalAlignment.TOP
        }
        .distinctUntilChanged()

    override suspend fun setDrawerVerticalAlignment(alignment: VerticalAlignment) {
        dataStore.edit { it[drawerVerticalAlignmentKey] = alignment.name }
    }

    private val gridCellSizeKey = intPreferencesKey("grid_cell_size_dp")

    override val gridCellSizeDp: Flow<Int> = dataStore.data
        .map { GridSettings.coerceCellSize(it[gridCellSizeKey] ?: GridSettings.DEFAULT_CELL_SIZE_DP) }
        .distinctUntilChanged()

    override suspend fun setGridCellSizeDp(cellSizeDp: Int) {
        dataStore.edit { it[gridCellSizeKey] = GridSettings.coerceCellSize(cellSizeDp) }
    }

    // The horizontal key is the old Side margins, so an install that had them keeps its value. The
    // vertical one is absent there and reads as 0, until onboarding completes on a new install or
    // External spacing is first changed.
    private val pageMarginKey = intPreferencesKey("page_margin_dp")
    private val pageMarginVerticalKey = intPreferencesKey("page_margin_vertical_dp")
    private val pageGapKey = intPreferencesKey("page_gap_dp")

    override val pageSpacing: Flow<PageSpacing> = dataStore.data
        .map { prefs ->
            PageSpacing(
                externalHorizontalDp = PageSpacing.coerce(prefs[pageMarginKey] ?: PageSpacing.DEFAULT_EXTERNAL_DP),
                externalVerticalDp = PageSpacing.coerce(prefs[pageMarginVerticalKey] ?: 0),
                gapDp = PageSpacing.coerce(prefs[pageGapKey] ?: PageSpacing.DEFAULT_GAP_DP),
            )
        }
        .distinctUntilChanged()

    override suspend fun setPageSpacing(spacing: PageSpacing) {
        dataStore.edit {
            it[pageMarginKey] = PageSpacing.coerce(spacing.externalHorizontalDp)
            it[pageMarginVerticalKey] = PageSpacing.coerce(spacing.externalVerticalDp)
            it[pageGapKey] = PageSpacing.coerce(spacing.gapDp)
        }
    }

    private val navShowOnHomeKey = booleanPreferencesKey("nav_show_on_home")
    private val navOrderKey = stringPreferencesKey("nav_order")
    private val navNamesKey = stringPreferencesKey("nav_names")
    private val navHiddenKey = stringPreferencesKey("nav_hidden")

    override val navBar: Flow<NavBarSettings> = dataStore.data
        .map { prefs ->
            val order = prefs[navOrderKey].orEmpty().split(',').mapNotNull { name -> NavTab.entries.firstOrNull { it.name == name } }
            val names = prefs[navNamesKey].orEmpty().lines().mapNotNull { line ->
                val tab = NavTab.entries.firstOrNull { it.name == line.substringBefore('=') }
                val name = line.substringAfter('=', "")
                if (tab == null || name.isBlank()) null else tab to name
            }.toMap()
            NavBarSettings(
                showOnHome = prefs[navShowOnHomeKey] ?: false,
                order = NavBarSettings.normalisedOrder(order),
                names = names,
                hidden = prefs[navHiddenKey].orEmpty().split(',').mapNotNull { n -> NavTab.entries.firstOrNull { it.name == n && it.hideable } }.toSet(),
            )
        }
        .distinctUntilChanged()

    override suspend fun setNavBar(settings: NavBarSettings) {
        dataStore.edit {
            it[navShowOnHomeKey] = settings.showOnHome
            it[navOrderKey] = NavBarSettings.normalisedOrder(settings.order).joinToString(",") { tab -> tab.name }
            it[navHiddenKey] = settings.hidden.filter { tab -> tab.hideable }.joinToString(",") { tab -> tab.name }
            it[navNamesKey] = settings.names.entries.joinToString("\n") { (tab, name) -> "${tab.name}=$name" }
        }
    }

    private val learnedHomeGesturesKey = stringSetPreferencesKey("learned_home_gestures")

    override val learnedHomeGestures: Flow<Set<HomeGesture>> = dataStore.data
        .map { prefs ->
            val stored = prefs[learnedHomeGesturesKey].orEmpty()
            HomeGesture.entries.filter { it.name in stored }.toSet()
        }
        .distinctUntilChanged()

    override suspend fun setHomeGestureLearned(gesture: HomeGesture) {
        dataStore.edit { it[learnedHomeGesturesKey] = it[learnedHomeGesturesKey].orEmpty() + gesture.name }
    }

    private val showStatusBarKey = booleanPreferencesKey("show_status_bar")

    override val showStatusBar: Flow<Boolean> =
        dataStore.data.map { it[showStatusBarKey] ?: false }.distinctUntilChanged()

    override suspend fun setShowStatusBar(show: Boolean) {
        dataStore.edit { it[showStatusBarKey] = show }
    }

    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")

    override val onboardingCompleted: Flow<Boolean> =
        dataStore.data.map { it[onboardingCompletedKey] ?: false }.distinctUntilChanged()

    override suspend fun setOnboardingCompleted() {
        dataStore.edit {
            // A new install starts with External spacing on every side; an existing one is left as it was.
            if (it[onboardingCompletedKey] != true && it[pageMarginVerticalKey] == null) {
                it[pageMarginVerticalKey] = it[pageMarginKey] ?: PageSpacing.DEFAULT_EXTERNAL_DP
            }
            it[onboardingCompletedKey] = true
        }
    }
}
