package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.core.result.fold
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.repository.feedsReadingWidgets
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.presentation.navigation.StorageGrantCoordinator
import io.github.woxakv.koreaderlauncher.presentation.navigation.StorageGrantUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Near-duplicate of OnboardingViewModel by design - if you're fixing a grant-flow bug here,
// check presentation/.../onboarding/OnboardingViewModel.kt too. The grant-dispatch logic itself
// is shared via StorageGrantCoordinator; what differs here is what happens around a successful
// grant - Settings doesn't navigate away and doesn't schedule periodic widget refresh on a
// koreader grant (only Onboarding, its first-grant path, does). Settings also refreshes the widgets
// when KOReader or Books access is removed, so that they say so.
@HiltViewModel
class SettingsViewModel @Inject constructor(
    hasKoreaderAccess: HasKoreaderAccessUseCase,
    grantKoreaderAccess: GrantKoreaderAccessUseCase,
    revokeKoreaderAccess: RevokeKoreaderAccessUseCase,
    hasBooksAccess: HasBooksAccessUseCase,
    grantBooksAccess: GrantBooksAccessUseCase,
    revokeBooksAccess: RevokeBooksAccessUseCase,
    private val widgetRefreshScheduler: WidgetRefreshScheduler,
    private val launcherSettings: LauncherSettingsRepository,
) : ViewModel() {

    private val grantCoordinator = StorageGrantCoordinator(
        hasKoreaderAccess = hasKoreaderAccess,
        grantKoreaderAccess = grantKoreaderAccess,
        revokeKoreaderAccess = revokeKoreaderAccess,
        hasBooksAccess = hasBooksAccess,
        grantBooksAccess = grantBooksAccess,
        revokeBooksAccess = revokeBooksAccess,
    )

    private val _state = MutableStateFlow(StorageGrantUiState())
    val state: StateFlow<StorageGrantUiState> = _state.asStateFlow()

    /** Whether opening the app drawer focuses search and shows the keyboard. */
    val autoOpenKeyboard: StateFlow<Boolean> = launcherSettings.autoOpenKeyboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun onAutoOpenKeyboardChange(enabled: Boolean) {
        viewModelScope.launch { launcherSettings.setAutoOpenKeyboard(enabled) }
    }

    /** The chosen Icon pack's package name, or null for the apps' own icons. */
    val iconPack: StateFlow<String?> = launcherSettings.iconPack
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onIconPackChange(packageName: String?) {
        viewModelScope.launch { launcherSettings.setIconPack(packageName) }
    }

    val grayscaleIcons: StateFlow<Boolean> = launcherSettings.grayscaleIcons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onGrayscaleIconsChange(enabled: Boolean) {
        viewModelScope.launch { launcherSettings.setGrayscaleIcons(enabled) }
    }

    val drawerArrangement: StateFlow<Arrangement> = launcherSettings.drawerArrangement
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Arrangement())

    fun onDrawerArrangementChange(arrangement: Arrangement) {
        viewModelScope.launch { launcherSettings.setDrawerArrangement(arrangement) }
    }

    /** Whether the app drawer launches the app at once when its search leaves exactly one. */
    val openSingleSearchMatch: StateFlow<Boolean> = launcherSettings.openSingleSearchMatch
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onOpenSingleSearchMatchChange(enabled: Boolean) {
        viewModelScope.launch { launcherSettings.setOpenSingleSearchMatch(enabled) }
    }

    /** Where the app drawer's list sits down the screen. */
    val drawerVerticalAlignment: StateFlow<VerticalAlignment> = launcherSettings.drawerVerticalAlignment
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VerticalAlignment.TOP)

    fun onDrawerVerticalAlignmentSelected(alignment: VerticalAlignment) {
        viewModelScope.launch { launcherSettings.setDrawerVerticalAlignment(alignment) }
    }

    init {
        refreshGrants()
    }

    /** Re-reads which folders are granted. */
    fun refreshGrants() {
        viewModelScope.launch {
            _state.value = StorageGrantUiState(grants = grantCoordinator.currentGrants())
        }
    }

    fun onTreeSelected(target: StorageTarget, treeUriString: String) {
        viewModelScope.launch {
            grantCoordinator.grant(target, treeUriString).fold(
                onSuccess = {
                    _state.update { it.copy(grants = it.grants + (target to true), error = null) }
                    refreshWidgetsAfterChange(target)
                },
                onFailure = { error -> _state.update { it.copy(error = error) } },
            )
        }
    }

    fun onRevoke(target: StorageTarget) {
        viewModelScope.launch {
            grantCoordinator.revoke(target)
            _state.update { it.copy(grants = it.grants + (target to false), error = null) }
            refreshWidgetsAfterChange(target)
        }
    }

    /** Reading widgets show KOReader's data and the Books folder's, so they must look again. */
    private fun refreshWidgetsAfterChange(target: StorageTarget) {
        if (target.feedsReadingWidgets) {
            widgetRefreshScheduler.requestImmediateRefresh()
        }
    }
}
