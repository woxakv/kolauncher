package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.ScreenLocker
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.gestures.SystemPanels
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

fun pinnedShortcut(label: String, packageName: String = "org.browser", profile: ProfileType = ProfileType.PERSONAL) =
    PinnedShortcut(
        id = ShortcutId(packageName = packageName, shortcutId = label.lowercase(), userSerial = 0),
        label = label,
        profile = profile,
    )

class FakeGestureBindingsRepository(bindings: GestureBindings = GestureBindings()) : GestureBindingsRepository {
    override val bindings = MutableStateFlow(bindings)

    override suspend fun setSwipeTarget(side: SwipeSide, target: GestureTarget?) {
        bindings.update {
            when (side) {
                SwipeSide.LEFT -> it.copy(swipeLeft = target)
                SwipeSide.RIGHT -> it.copy(swipeRight = target)
            }
        }
    }

    override suspend fun setSwipeDown(action: SwipeDownAction) {
        bindings.update { it.copy(swipeDown = action) }
    }

    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        bindings.update { it.copy(doubleTapToLock = enabled) }
    }

    override suspend fun setVolumeKeys(enabled: Boolean) {
        bindings.update { it.copy(volumeKeys = enabled) }
    }

    override suspend fun setVolumeKeysReversed(enabled: Boolean) {
        bindings.update { it.copy(volumeKeysReversed = enabled) }
    }
}

class FakePinnedShortcutsRepository(shortcuts: List<PinnedShortcut> = emptyList()) : PinnedShortcutsRepository {
    val shortcuts = MutableStateFlow(shortcuts)
    val launched = mutableListOf<ShortcutId>()
    val unpinned = mutableListOf<ShortcutId>()

    override fun pinnedShortcuts(): Flow<List<PinnedShortcut>> = shortcuts
    override fun launch(shortcut: ShortcutId) { launched += shortcut }
    override fun unpin(shortcut: ShortcutId) {
        unpinned += shortcut
        shortcuts.update { list -> list.filterNot { it.id == shortcut } }
    }
}

class FakeScreenLocker(var granted: Boolean = true) : ScreenLocker {
    var locks = 0
    var permissionRequests = 0

    override fun canLock() = granted

    override fun lock(): Boolean {
        if (granted) locks++
        return granted
    }

    override fun requestPermission() { permissionRequests++ }
}

class FakeSystemPanels : SystemPanels {
    val opened = mutableListOf<String>()
    override fun expandNotifications() { opened += "notifications" }
    override fun openSearch() { opened += "search" }
}
