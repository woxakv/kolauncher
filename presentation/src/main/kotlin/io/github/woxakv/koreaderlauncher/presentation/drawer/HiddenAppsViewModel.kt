package io.github.woxakv.koreaderlauncher.presentation.drawer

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
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HiddenAppsUiState(
    val query: String = "",
    val apps: List<InstalledApp> = emptyList(),
)

/** The hidden-apps view, opened from Settings: lists hidden apps and unhides them. */
@HiltViewModel
class HiddenAppsViewModel @Inject constructor(
    private val catalog: AppCatalog,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val state: StateFlow<HiddenAppsUiState> = combine(catalog.hiddenApps(), _query) { apps, query ->
        HiddenAppsUiState(query = query, apps = searchByLabel(apps, query) { it.label })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HiddenAppsUiState())

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun onUnhide(app: InstalledApp) {
        viewModelScope.launch { catalog.unhide(app.id) }
    }
}
