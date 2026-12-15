package io.github.woxakv.koreaderlauncher.data.gestures

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Stored in the app's shared DataStore<Preferences>; each swipe target as a small JSON object. */
@Singleton
class DataStoreGestureBindingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : GestureBindingsRepository {

    private val swipeLeftKey = stringPreferencesKey("gesture_swipe_left")
    private val swipeRightKey = stringPreferencesKey("gesture_swipe_right")
    private val swipeDownKey = stringPreferencesKey("gesture_swipe_down")
    private val doubleTapToLockKey = booleanPreferencesKey("gesture_double_tap_lock")
    private val volumeKeysKey = booleanPreferencesKey("gesture_volume_keys")
    private val volumeKeysReversedKey = booleanPreferencesKey("gesture_volume_keys_reversed")

    override val bindings: Flow<GestureBindings> = dataStore.data.map { prefs ->
        GestureBindings(
            swipeLeft = prefs[swipeLeftKey]?.let(::decodeTarget),
            swipeRight = prefs[swipeRightKey]?.let(::decodeTarget),
            swipeDown = prefs[swipeDownKey]
                ?.let { stored -> SwipeDownAction.entries.firstOrNull { it.name == stored } }
                ?: SwipeDownAction.NOTIFICATIONS,
            doubleTapToLock = prefs[doubleTapToLockKey] ?: false,
            volumeKeys = prefs[volumeKeysKey] ?: false,
            volumeKeysReversed = prefs[volumeKeysReversedKey] ?: false,
        )
    }.distinctUntilChanged()

    override suspend fun setSwipeTarget(side: SwipeSide, target: GestureTarget?) {
        val key = when (side) {
            SwipeSide.LEFT -> swipeLeftKey
            SwipeSide.RIGHT -> swipeRightKey
        }
        dataStore.edit { prefs ->
            if (target == null) prefs.remove(key) else prefs[key] = json.encodeToString(TargetDto.serializer(), target.toDto())
        }
    }

    override suspend fun setSwipeDown(action: SwipeDownAction) {
        dataStore.edit { it[swipeDownKey] = action.name }
    }

    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[doubleTapToLockKey] = enabled }
    }

    override suspend fun setVolumeKeys(enabled: Boolean) {
        dataStore.edit { it[volumeKeysKey] = enabled }
    }

    override suspend fun setVolumeKeysReversed(enabled: Boolean) {
        dataStore.edit { it[volumeKeysReversedKey] = enabled }
    }

    /** An unreadable target (say, from a newer version) reads as "off" rather than failing. */
    private fun decodeTarget(stored: String): GestureTarget? =
        runCatching { json.decodeFromString(TargetDto.serializer(), stored).toDomain() }.getOrNull()

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private sealed interface TargetDto {
    @Serializable
    @SerialName("app")
    data class App(val packageName: String, val activityName: String, val userSerial: Long) : TargetDto

    @Serializable
    @SerialName("shortcut")
    data class Shortcut(val packageName: String, val shortcutId: String, val userSerial: Long) : TargetDto

    @Serializable
    @SerialName("screen")
    data class Screen(val screen: String) : TargetDto
}

private fun GestureTarget.toDto(): TargetDto = when (this) {
    is GestureTarget.App -> TargetDto.App(app.packageName, app.activityName, app.userSerial)
    is GestureTarget.Shortcut -> TargetDto.Shortcut(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial)
    is GestureTarget.Screen -> TargetDto.Screen(screen.name)
}

private fun TargetDto.toDomain(): GestureTarget = when (this) {
    is TargetDto.App -> GestureTarget.App(AppId(packageName, activityName, userSerial))
    is TargetDto.Shortcut -> GestureTarget.Shortcut(ShortcutId(packageName, shortcutId, userSerial))
    is TargetDto.Screen -> NavTab.entries.firstOrNull { it.name == screen && it != NavTab.HOME }?.let { GestureTarget.Screen(it) }
        ?: error("Unknown screen")
}
