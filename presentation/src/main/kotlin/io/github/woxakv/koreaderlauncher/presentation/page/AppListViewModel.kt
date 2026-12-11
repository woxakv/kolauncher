package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.page.AppListEntry
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.entries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * What the App Lists on the Page show and open. Labels are looked up from [AppCatalog] each time,
 * so a drawer rename shows in every list; apps hidden from the drawer still show in a list.
 */
@HiltViewModel
class AppListViewModel @Inject constructor(
    appCatalog: AppCatalog,
    private val appActions: AppActions,
) : ViewModel() {

    /** Every installed app, hidden ones included, with renamed labels. Collect it to stay current. */
    val installed: StateFlow<List<InstalledApp>> =
        combine(appCatalog.visibleApps(), appCatalog.hiddenApps()) { visible, hidden -> visible + hidden }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun entries(list: LauncherWidget.AppList): List<AppListEntry> = list.entries(installed.value)

    /** Launches an installed entry's app. Empty and unavailable entries are the caller's to handle. */
    fun onEntryTapped(entry: AppListEntry) {
        if (entry is AppListEntry.App) appActions.launch(entry.app)
    }
}
