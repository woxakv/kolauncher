package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.ScreenNames
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.labelOf
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.ScreenLocker
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A null label means the swipe is off. */
data class GestureSettingsUiState(
    val swipeLeftLabel: String? = null,
    val swipeRightLabel: String? = null,
    val swipeDown: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTapToLock: Boolean = false,
    val volumeKeys: Boolean = false,
    val volumeKeysReversed: Boolean = false,
    val lockPermissionGranted: Boolean = false,
    val showStatusBar: Boolean = false,
)

/** Settings for the Page's gestures and the status bar. */
@HiltViewModel
class GestureSettingsViewModel @Inject constructor(
    private val bindings: GestureBindingsRepository,
    catalog: AppCatalog,
    shortcuts: PinnedShortcutsRepository,
    private val launcherSettings: LauncherSettingsRepository,
    private val screenLocker: ScreenLocker,
    private val names: ScreenNames,
) : ViewModel() {

    // Granting happens in system settings, so this is re-read on every resume.
    private val lockPermissionGranted = MutableStateFlow(screenLocker.canLock())

    val state: StateFlow<GestureSettingsUiState> = combine(
        bindings.bindings,
        catalog.visibleApps(),
        shortcuts.pinnedShortcuts(),
        launcherSettings.showStatusBar,
        lockPermissionGranted,
    ) { bound, apps, pinned, showStatusBar, granted ->
        GestureSettingsUiState(
            swipeLeftLabel = bound.swipeLeft?.label(apps, pinned, names),
            swipeRightLabel = bound.swipeRight?.label(apps, pinned, names),
            swipeDown = bound.swipeDown,
            doubleTapToLock = bound.doubleTapToLock,
            volumeKeys = bound.volumeKeys,
            volumeKeysReversed = bound.volumeKeysReversed,
            lockPermissionGranted = granted,
            showStatusBar = showStatusBar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GestureSettingsUiState())

    fun onResume() {
        lockPermissionGranted.value = screenLocker.canLock()
    }

    /** A null [target] turns the swipe off. */
    fun onSwipeTargetChosen(side: SwipeSide, target: GestureTarget?) {
        viewModelScope.launch { bindings.setSwipeTarget(side, target) }
    }

    fun onSwipeDownChange(action: SwipeDownAction) {
        viewModelScope.launch { bindings.setSwipeDown(action) }
    }

    fun onDoubleTapToLockChange(enabled: Boolean) {
        viewModelScope.launch { bindings.setDoubleTapToLock(enabled) }
        if (enabled && !screenLocker.canLock()) screenLocker.requestPermission()
    }

    fun onVolumeKeysChange(enabled: Boolean) {
        viewModelScope.launch { bindings.setVolumeKeys(enabled) }
    }

    fun onVolumeKeysReversedChange(enabled: Boolean) {
        viewModelScope.launch { bindings.setVolumeKeysReversed(enabled) }
    }

    fun onRequestLockPermission() = screenLocker.requestPermission()

    fun onShowStatusBarChange(show: Boolean) {
        viewModelScope.launch { launcherSettings.setShowStatusBar(show) }
    }
}

/** Hidden or uninstalled apps aren't in [apps]: their package name stands in. */
private fun GestureTarget.label(apps: List<InstalledApp>, pinned: List<PinnedShortcut>, names: ScreenNames): String = when (this) {
    is GestureTarget.App -> apps.labelOf(app)
    is GestureTarget.Shortcut -> pinned.firstOrNull { it.id == shortcut }?.label ?: shortcut.packageName
    is GestureTarget.Screen -> names.openScreen(screen)
}
