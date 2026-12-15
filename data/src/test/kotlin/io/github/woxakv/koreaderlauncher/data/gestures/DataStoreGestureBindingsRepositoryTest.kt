package io.github.woxakv.koreaderlauncher.data.gestures

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class DataStoreGestureBindingsRepositoryTest {

    private val file = File.createTempFile("gesture_bindings_test", ".preferences_pb").apply {
        delete()
        deleteOnExit()
    }
    private val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
    private val repository = DataStoreGestureBindingsRepository(dataStore)

    private val camera = GestureTarget.App(AppId("org.camera", "org.camera.Main", userSerial = 10))
    private val article = GestureTarget.Shortcut(ShortcutId("org.browser", "https://example.com/a:b", userSerial = 0))

    @Test
    fun `nothing is bound by default and swipe down opens notifications`() = runTest {
        assertEquals(GestureBindings(), repository.bindings.first())
        assertEquals(SwipeDownAction.NOTIFICATIONS, repository.bindings.first().swipeDown)
    }

    @Test
    fun `stores apps, shortcuts and the other gesture settings`() = runTest {
        repository.setSwipeTarget(SwipeSide.LEFT, camera)
        repository.setSwipeTarget(SwipeSide.RIGHT, article)
        repository.setSwipeDown(SwipeDownAction.SEARCH)
        repository.setDoubleTapToLock(true)

        assertEquals(
            GestureBindings(swipeLeft = camera, swipeRight = article, swipeDown = SwipeDownAction.SEARCH, doubleTapToLock = true),
            repository.bindings.first(),
        )
    }

    @Test
    fun `volume keys and reverse are off by default and are stored`() = runTest {
        assertEquals(false, repository.bindings.first().volumeKeys)
        repository.setVolumeKeys(true)
        repository.setVolumeKeysReversed(true)

        assertEquals(
            GestureBindings(volumeKeys = true, volumeKeysReversed = true),
            repository.bindings.first(),
        )
    }

    @Test
    fun `a null target turns the swipe off`() = runTest {
        repository.setSwipeTarget(SwipeSide.LEFT, camera)
        repository.setSwipeTarget(SwipeSide.LEFT, null)

        assertEquals(null, repository.bindings.first().swipeLeft)
    }

    @Test
    fun `a swipe can open one of the launcher's own screens`() = runTest {
        repository.setSwipeTarget(SwipeSide.LEFT, GestureTarget.Screen(io.github.woxakv.koreaderlauncher.domain.navigation.NavTab.LIBRARY))

        assertEquals(
            GestureTarget.Screen(io.github.woxakv.koreaderlauncher.domain.navigation.NavTab.LIBRARY),
            repository.bindings.first().swipeLeft,
        )
    }
}
