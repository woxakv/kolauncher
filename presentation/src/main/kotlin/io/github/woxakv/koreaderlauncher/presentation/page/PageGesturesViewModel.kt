package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.ScreenLocker
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.gestures.SystemPanels
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Runs the Page's gestures as the user bound them: swipes past the first or last Page, swipe down
 * and double-tap. Turning Pages and opening the drawer are handled elsewhere.
 */
@HiltViewModel
class PageGesturesViewModel @Inject constructor(
    gestureBindings: GestureBindingsRepository,
    private val appActions: AppActions,
    private val shortcuts: PinnedShortcutsRepository,
    private val screenLocker: ScreenLocker,
    private val systemPanels: SystemPanels,
    private val launcherSettings: LauncherSettingsRepository,
) : ViewModel() {

    // Eager, so a gesture right after the Page appears already sees the stored bindings.
    private val bindings: StateFlow<GestureBindings> =
        gestureBindings.bindings.stateIn(viewModelScope, SharingStarted.Eagerly, GestureBindings())

    /** [openScreen] opens one of the launcher's own screens when that is what the swipe is bound to. */
    fun onSwipePastEdge(turn: PageTurn, openScreen: (NavTab) -> Unit = {}) {
        val side = when (turn) {
            PageTurn.PastLast -> SwipeSide.LEFT
            PageTurn.PastFirst -> SwipeSide.RIGHT
            is PageTurn.ToPage -> return
        }
        when (val target = bindings.value.target(side)) {
            is GestureTarget.App -> appActions.launch(target.app)
            is GestureTarget.Shortcut -> shortcuts.launch(target.shortcut)
            is GestureTarget.Screen -> openScreen(target.screen)
            null -> Unit
        }
    }

    /** The drawer itself is opened by navigation; this only remembers the user knows how. */
    fun onDrawerOpened() {
        viewModelScope.launch { launcherSettings.setHomeGestureLearned(HomeGesture.OPEN_DRAWER) }
    }

    fun onSwipeDown() {
        when (bindings.value.swipeDown) {
            SwipeDownAction.NOTIFICATIONS -> systemPanels.expandNotifications()
            SwipeDownAction.SEARCH -> systemPanels.openSearch()
            SwipeDownAction.NOTHING -> Unit
        }
    }

    fun onDoubleTap() {
        if (!bindings.value.doubleTapToLock) return
        if (!screenLocker.lock()) screenLocker.requestPermission()
    }
}
