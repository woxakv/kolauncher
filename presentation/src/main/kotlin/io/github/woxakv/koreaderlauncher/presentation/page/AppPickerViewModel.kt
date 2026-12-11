package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Picks one installed app for a Launcher widget, such as the app a Clock opens. Lists apps as the
 * drawer does: hidden apps left out, renamed labels applied.
 */
@HiltViewModel
class AppPickerViewModel @Inject constructor(
    appCatalog: AppCatalog,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Every app the user hasn't hidden, unfiltered: also how a chosen app's label is found. */
    val installed: StateFlow<List<InstalledApp>> = appCatalog.visibleApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val apps: StateFlow<List<InstalledApp>> = combine(installed, _query) { apps, query ->
        searchByLabel(apps, query) { it.label }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(query: String) {
        _query.value = query
    }
}
