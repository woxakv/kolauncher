package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.presentation.FakeAppActions
import io.github.woxakv.koreaderlauncher.presentation.FakeGestureBindingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakePinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeScreenLocker
import io.github.woxakv.koreaderlauncher.presentation.FakeSystemPanels
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import io.github.woxakv.koreaderlauncher.presentation.pinnedShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageGesturesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val camera = installedApp("Camera").id
    private val dialer = installedApp("Phone").id
    private val article = pinnedShortcut("Article").id

    private val bindings = FakeGestureBindingsRepository()
    private val apps = FakeAppActions()
    private val shortcuts = FakePinnedShortcutsRepository()
    private val locker = FakeScreenLocker()
    private val panels = FakeSystemPanels()

    private fun viewModel() = PageGesturesViewModel(bindings, apps, shortcuts, locker, panels, FakeLauncherSettingsRepository())

    @Test
    fun `swiping left past the last Page opens the swipe-left app, right past the first the swipe-right app`() = runTest {
        bindings.bindings.value = GestureBindings(swipeLeft = GestureTarget.App(camera), swipeRight = GestureTarget.App(dialer))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onSwipePastEdge(PageTurn.PastLast)
        viewModel.onSwipePastEdge(PageTurn.PastFirst)

        assertEquals(listOf(camera, dialer), apps.launched)
    }

    @Test
    fun `a swipe bound to a pinned shortcut launches the shortcut`() = runTest {
        bindings.bindings.value = GestureBindings(swipeLeft = GestureTarget.Shortcut(article))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onSwipePastEdge(PageTurn.PastLast)

        assertEquals(listOf(article), shortcuts.launched)
        assertEquals(emptyList<Any>(), apps.launched)
    }

    @Test
    fun `a swipe that is off does nothing`() = runTest {
        bindings.bindings.value = GestureBindings(swipeLeft = GestureTarget.App(camera), swipeRight = null)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onSwipePastEdge(PageTurn.PastFirst)

        assertEquals(emptyList<Any>(), apps.launched)
    }

    @Test
    fun `swiping down runs the chosen action`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onSwipeDown()

        bindings.setSwipeDown(SwipeDownAction.SEARCH)
        advanceUntilIdle()
        viewModel.onSwipeDown()

        bindings.setSwipeDown(SwipeDownAction.NOTHING)
        advanceUntilIdle()
        viewModel.onSwipeDown()

        assertEquals(listOf("notifications", "search"), panels.opened)
    }

    @Test
    fun `double-tap locks the screen only when the setting is on`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onDoubleTap()
        assertEquals(0, locker.locks)

        bindings.setDoubleTapToLock(true)
        advanceUntilIdle()
        viewModel.onDoubleTap()
        assertEquals(1, locker.locks)
    }

    @Test
    fun `double-tap asks for the lock permission when it is missing`() = runTest {
        bindings.bindings.value = GestureBindings(doubleTapToLock = true)
        locker.granted = false
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onDoubleTap()

        assertEquals(0, locker.locks)
        assertEquals(1, locker.permissionRequests)
    }
}
