package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.FakeScreenNames
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.presentation.FakeAppOverridesRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeGestureBindingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakePinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeScreenLocker
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import io.github.woxakv.koreaderlauncher.presentation.pinnedShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GestureSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val camera = installedApp("Camera")
    private val article = pinnedShortcut("Article")
    private val overrides = FakeAppOverridesRepository()
    private val catalog = AppCatalog(FakeInstalledAppsRepository(listOf(camera)), overrides)
    private val shortcuts = FakePinnedShortcutsRepository(listOf(article))
    private val bindings = FakeGestureBindingsRepository()
    private val settings = FakeLauncherSettingsRepository()
    private val locker = FakeScreenLocker(granted = false)

    private fun TestScope.viewModel(): GestureSettingsViewModel {
        val viewModel = GestureSettingsViewModel(bindings, catalog, shortcuts, settings, locker, FakeScreenNames)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `binding a swipe to an app shows the app's name, as renamed`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        assertEquals(null, viewModel.state.value.swipeLeftLabel)

        viewModel.onSwipeTargetChosen(SwipeSide.LEFT, GestureTarget.App(camera.id))
        overrides.setLabel(camera.id, "Photos")
        advanceUntilIdle()

        assertEquals(GestureTarget.App(camera.id), bindings.bindings.value.swipeLeft)
        assertEquals("Photos", viewModel.state.value.swipeLeftLabel)
    }

    @Test
    fun `a swipe can be bound to a pinned shortcut, and turned off`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        viewModel.onSwipeTargetChosen(SwipeSide.RIGHT, GestureTarget.Shortcut(article.id))
        advanceUntilIdle()
        assertEquals("Article", viewModel.state.value.swipeRightLabel)

        viewModel.onSwipeTargetChosen(SwipeSide.RIGHT, null)
        advanceUntilIdle()
        assertEquals(null, bindings.bindings.value.swipeRight)
        assertEquals(null, viewModel.state.value.swipeRightLabel)
    }

    @Test
    fun `a target that is no longer installed is named by its package`() = runTest(testDispatcher) {
        bindings.bindings.value = GestureBindings(swipeLeft = GestureTarget.App(installedApp("Gone").id))
        val viewModel = viewModel()

        assertEquals("pkg.gone", viewModel.state.value.swipeLeftLabel)
    }

    @Test
    fun `swipe-down action and status bar visibility are stored`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        viewModel.onSwipeDownChange(SwipeDownAction.SEARCH)
        viewModel.onShowStatusBarChange(true)
        advanceUntilIdle()

        assertEquals(SwipeDownAction.SEARCH, viewModel.state.value.swipeDown)
        assertTrue(viewModel.state.value.showStatusBar)
        assertTrue(settings.showStatusBar.value)
    }

    @Test
    fun `turning double-tap lock on asks for the permission when it is missing`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.lockPermissionGranted)

        viewModel.onDoubleTapToLockChange(true)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.doubleTapToLock)
        assertEquals(1, locker.permissionRequests)
    }

    @Test
    fun `the permission is checked again when Settings comes back`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        locker.granted = true
        viewModel.onResume()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.lockPermissionGranted)
    }

    @Test
    fun `turning double-tap lock on with the permission granted asks nothing`() = runTest(testDispatcher) {
        locker.granted = true
        val viewModel = viewModel()

        viewModel.onDoubleTapToLockChange(true)
        advanceUntilIdle()

        assertEquals(0, locker.permissionRequests)
    }
}
