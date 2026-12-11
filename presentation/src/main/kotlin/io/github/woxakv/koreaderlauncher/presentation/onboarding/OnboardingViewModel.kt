package io.github.woxakv.koreaderlauncher.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.core.result.fold
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyEinkPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.onboarding.CompleteOnboardingUseCase
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfoProvider
import io.github.woxakv.koreaderlauncher.domain.eink.EinkDetector
import io.github.woxakv.koreaderlauncher.domain.launcher.DefaultLauncherChecker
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Near-duplicate of SettingsViewModel by design (see plan 015's Context & decisions) - if you're
// fixing a grant-flow bug here, check presentation/.../settings/SettingsViewModel.kt too. The
// grant-dispatch logic itself is shared via StorageGrantCoordinator; what differs here is what
// happens around a successful grant (navigating on Continue, scheduling periodic widget
// refresh on a koreader grant) - Settings doesn't do either.
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    hasKoreaderAccess: HasKoreaderAccessUseCase,
    grantKoreaderAccess: GrantKoreaderAccessUseCase,
    revokeKoreaderAccess: RevokeKoreaderAccessUseCase,
    hasBooksAccess: HasBooksAccessUseCase,
    grantBooksAccess: GrantBooksAccessUseCase,
    revokeBooksAccess: RevokeBooksAccessUseCase,
    private val widgetRefreshScheduler: WidgetRefreshScheduler,
    private val defaultLauncherChecker: DefaultLauncherChecker,
    deviceInfoProvider: DeviceInfoProvider,
    private val applyEinkPreset: ApplyEinkPresetUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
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

    private val _isDefaultLauncher = MutableStateFlow(defaultLauncherChecker.isDefaultLauncher())

    /** Drives the "make KoLauncher your home app" step. */
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _einkPresetSelected =
        MutableStateFlow(EinkDetector.isEink(deviceInfoProvider.deviceInfo()))

    /**
     * Whether Continue applies the E-ink preset. E-ink detection only seeds this default; the
     * user can change it here, and nothing later re-applies or enforces it.
     */
    val einkPresetSelected: StateFlow<Boolean> = _einkPresetSelected.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = StorageGrantUiState(grants = grantCoordinator.currentGrants())
        }
    }

    /**
     * Re-reads the home-app role whenever Onboarding comes back to the
     * foreground. This, not the role dialog's ActivityResult, is what marks
     * the step done: MainActivity is singleTask, and on-device results from a
     * singleTask activity have been unreliable, and the pre-Android 10 fallback opens system
     * Settings, which returns no result at all.
     */
    fun onResumed() {
        _isDefaultLauncher.value = defaultLauncherChecker.isDefaultLauncher()
    }

    fun onTreeSelected(target: StorageTarget, treeUriString: String) {
        viewModelScope.launch {
            grantCoordinator.grant(target, treeUriString).fold(
                onSuccess = {
                    _state.update { it.copy(grants = it.grants + (target to true), error = null) }
                    if (target == StorageTarget.KOREADER) {
                        widgetRefreshScheduler.schedulePeriodicRefresh()
                    }
                    // A Books grant starts the Library scan of any widget already placed.
                    if (target.feedsReadingWidgets) {
                        widgetRefreshScheduler.requestImmediateRefresh()
                    }
                },
                onFailure = { error -> _state.update { it.copy(error = error.message) } },
            )
        }
    }

    fun onEinkPresetSelectedChange(selected: Boolean) {
        _einkPresetSelected.value = selected
    }

    /**
     * Applies the E-ink preset if it is selected and remembers that onboarding is done (it never
     * shows again), then calls [onDone] to leave Onboarding.
     */
    fun onContinue(onDone: () -> Unit) {
        viewModelScope.launch {
            if (_einkPresetSelected.value) applyEinkPreset()
            completeOnboarding()
            onDone()
        }
    }
}
