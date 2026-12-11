package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The bottom navigation bar's settings, for the bar itself and for the Settings sub-page that edits them. */
@HiltViewModel
class NavBarViewModel @Inject constructor(
    private val launcherSettings: LauncherSettingsRepository,
) : ViewModel() {

    val settings: StateFlow<NavBarSettings> = launcherSettings.navBar
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NavBarSettings())

    fun onShowOnHomeChange(show: Boolean) = edit { it.copy(showOnHome = show) }

    fun onShownChange(tab: NavTab, shown: Boolean) = edit { it.withShown(tab, shown) }

    fun onMove(tab: NavTab, by: Int) = edit { it.moved(tab, by) }

    fun onRename(tab: NavTab, name: String) = edit { it.renamed(tab, name) }

    private fun edit(change: (NavBarSettings) -> NavBarSettings) {
        viewModelScope.launch { launcherSettings.setNavBar(change(launcherSettings.navBar.first())) }
    }
}
