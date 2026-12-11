package io.github.woxakv.koreaderlauncher.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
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

    private val drawerIconsKey = stringPreferencesKey("drawer_icons")

    override val drawerIcons: Flow<IconPosition> = dataStore.data
        .map { prefs -> IconPosition.entries.firstOrNull { it.name == prefs[drawerIconsKey] } ?: IconPosition.OFF }
        .distinctUntilChanged()

    override suspend fun setDrawerIcons(position: IconPosition) {
        dataStore.edit { it[drawerIconsKey] = position.name }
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

    private val pageMarginKey = intPreferencesKey("page_margin_dp")

    override val pageMarginDp: Flow<Int> = dataStore.data
        .map { GridSettings.coercePageMargin(it[pageMarginKey] ?: GridSettings.DEFAULT_PAGE_MARGIN_DP) }
        .distinctUntilChanged()

    override suspend fun setPageMarginDp(marginDp: Int) {
        dataStore.edit { it[pageMarginKey] = GridSettings.coercePageMargin(marginDp) }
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
        dataStore.edit { it[onboardingCompletedKey] = true }
    }
}
