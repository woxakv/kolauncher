package io.github.woxakv.koreaderlauncher.domain.gestures

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.flow.Flow

/** What a swipe left or right opens. */
sealed interface GestureTarget {
    data class App(val app: AppId) : GestureTarget
    data class Shortcut(val shortcut: ShortcutId) : GestureTarget

    /** One of the launcher's own screens: Library, Stats, Vocabulary or Settings (never Home). */
    data class Screen(val screen: NavTab) : GestureTarget
}

/**
 * The sideways swipes that open an app. They only fire past the edge of the Pages: swiping left
 * on the last Page, or right on the first. Elsewhere a sideways swipe turns the Page.
 */
enum class SwipeSide {
    /** Finger moves right to left, on the last Page. */
    LEFT,

    /** Finger moves left to right, on the first Page. */
    RIGHT,
}

enum class SwipeDownAction { NOTIFICATIONS, SEARCH, NOTHING }

/**
 * The user's gesture settings. A null swipe target means that swipe is off.
 * [doubleTapToLock] needs a permission as well: see [ScreenLocker].
 */
data class GestureBindings(
    val swipeLeft: GestureTarget? = null,
    val swipeRight: GestureTarget? = null,
    val swipeDown: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTapToLock: Boolean = false,
    /** Turn pages with the volume buttons; the keys then no longer change the volume on the launcher's screens. */
    val volumeKeys: Boolean = false,
    /** Volume up is "next" instead of volume down. */
    val volumeKeysReversed: Boolean = false,
) {
    fun target(side: SwipeSide): GestureTarget? = when (side) {
        SwipeSide.LEFT -> swipeLeft
        SwipeSide.RIGHT -> swipeRight
    }
}

interface GestureBindingsRepository {
    val bindings: Flow<GestureBindings>

    /** A null [target] turns the swipe off. */
    suspend fun setSwipeTarget(side: SwipeSide, target: GestureTarget?)

    suspend fun setSwipeDown(action: SwipeDownAction)

    suspend fun setDoubleTapToLock(enabled: Boolean)

    suspend fun setVolumeKeys(enabled: Boolean)

    suspend fun setVolumeKeysReversed(enabled: Boolean)

}

/**
 * Turns the screen off. On Android 9 and later this goes through the launcher's accessibility
 * service; before that, through device admin. Either needs the user to grant it in system settings.
 */
interface ScreenLocker {
    /** Whether [lock] can work right now. */
    fun canLock(): Boolean

    /** Locks the screen. Returns false, doing nothing, when the permission is missing. */
    fun lock(): Boolean

    /** Opens the system screen where the user grants the permission [lock] needs. */
    fun requestPermission()
}

/** System screens a swipe down can open. */
interface SystemPanels {
    fun expandNotifications()
    fun openSearch()
}
