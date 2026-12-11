package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GestureHintTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the hint goes once the drawer has been opened and the Page edited`() = runTest(dispatcher) {
        val settings = FakeLauncherSettingsRepository()
        val viewModel = testPageViewModel(FakePageLayoutRepository(), settings)
        viewModel.state.launchIn(backgroundScope)
        assertTrue(viewModel.state.value.showGestureHint)

        viewModel.onEditGesture()
        assertTrue(viewModel.state.value.showGestureHint)

        settings.setHomeGestureLearned(HomeGesture.OPEN_DRAWER)
        assertFalse(viewModel.state.value.showGestureHint)
    }
}
