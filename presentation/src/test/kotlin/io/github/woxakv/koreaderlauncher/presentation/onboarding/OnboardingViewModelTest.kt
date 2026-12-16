package io.github.woxakv.koreaderlauncher.presentation.onboarding

import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfo
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfoProvider
import io.github.woxakv.koreaderlauncher.domain.launcher.DefaultLauncherChecker
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.onboarding.CompleteOnboardingUseCase
import io.github.woxakv.koreaderlauncher.presentation.FakeAppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.testApplyEinkPreset
import io.github.woxakv.koreaderlauncher.presentation.FakeStorageAccessRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeDefaultLauncherChecker(var isDefault: Boolean) : DefaultLauncherChecker {
        override fun isDefaultLauncher(): Boolean = isDefault
    }

    private object NoOpWidgetRefreshScheduler : WidgetRefreshScheduler {
        override fun schedulePeriodicRefresh() = Unit
        override fun refreshWordOfTheDay() = Unit
        override fun requestLibraryScan() = Unit
        override fun requestImmediateRefresh() = Unit
    }

    private val appearanceSettings = FakeAppearanceSettingsRepository()
    private val launcherSettings = FakeLauncherSettingsRepository()

    private val palma2 = DeviceInfo(
        brand = "Onyx",
        manufacturer = "ONYX",
        model = "Palma2",
        maxRefreshRate = 60f,
        hasOnyxClass = true,
    )

    private val pixel = DeviceInfo(
        brand = "google",
        manufacturer = "Google",
        model = "Pixel 8",
        maxRefreshRate = 120f,
        hasOnyxClass = false,
    )

    private fun buildViewModel(
        checker: DefaultLauncherChecker = FakeDefaultLauncherChecker(isDefault = true),
        device: DeviceInfo = pixel,
    ): OnboardingViewModel {
        val repository = FakeStorageAccessRepository()
        return OnboardingViewModel(
            hasKoreaderAccess = HasKoreaderAccessUseCase(repository),
            grantKoreaderAccess = GrantKoreaderAccessUseCase(repository),
            revokeKoreaderAccess = RevokeKoreaderAccessUseCase(repository),
            hasBooksAccess = HasBooksAccessUseCase(repository),
            grantBooksAccess = GrantBooksAccessUseCase(repository),
            revokeBooksAccess = RevokeBooksAccessUseCase(repository),
            widgetRefreshScheduler = NoOpWidgetRefreshScheduler,
            defaultLauncherChecker = checker,
            deviceInfoProvider = DeviceInfoProvider { device },
            applyEinkPreset = testApplyEinkPreset(appearanceSettings),
            completeOnboarding = CompleteOnboardingUseCase(launcherSettings),
        )
    }

    @Test
    fun `continuing remembers that onboarding is done`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(FakeDefaultLauncherChecker(isDefault = true))
        var left = false

        viewModel.onContinue { left = true }
        advanceUntilIdle()

        assertTrue(launcherSettings.onboardingCompleted.value)
        assertTrue(left)
    }

    @Test
    fun `skipping the KOReader folder still finishes onboarding, and it is remembered`() = runTest(testDispatcher) {
        val viewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.grants[StorageTarget.KOREADER])

        var left = false
        viewModel.onContinue { left = true }
        advanceUntilIdle()

        assertTrue(left)
        assertTrue(launcherSettings.onboardingCompleted.value)
    }

    @Test
    fun `the button reads Skip For Now until the KOReader folder is chosen`() {
        assertEquals(R.string.skip_for_now, continueLabel(koreaderAccessGranted = false, booksAccessGranted = false))
        assertEquals(R.string.skip_for_now, continueLabel(koreaderAccessGranted = false, booksAccessGranted = true))
        assertEquals(R.string.continue_without_covers, continueLabel(true, false))
        assertEquals(R.string.continue_label, continueLabel(true, true))
    }

    @Test
    fun `offers the default-launcher step when the app is not the home app`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(FakeDefaultLauncherChecker(isDefault = false))
        advanceUntilIdle()

        assertFalse(viewModel.isDefaultLauncher.value)
    }

    @Test
    fun `the step completes once the user returns having made the app the home app`() = runTest(testDispatcher) {
        val checker = FakeDefaultLauncherChecker(isDefault = false)
        val viewModel = buildViewModel(checker)
        advanceUntilIdle()

        // The user picks KoLauncher in the system's home-app dialog, then comes back.
        checker.isDefault = true
        viewModel.onResumed()

        assertTrue(viewModel.isDefaultLauncher.value)
    }

    @Test
    fun `the E-ink preset is offered pre-selected on a detected e-ink device`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(device = palma2)

        assertTrue(viewModel.einkPresetSelected.value)
    }

    @Test
    fun `the E-ink preset is offered unselected on a standard device`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(device = pixel)

        assertFalse(viewModel.einkPresetSelected.value)
    }

    @Test
    fun `continuing with the E-ink preset selected applies it, then moves on`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(device = palma2)
        var continued = false

        viewModel.onContinue { continued = true }
        advanceUntilIdle()

        assertTrue(continued)
        val appearance = appearanceSettings.appearance.value
        assertEquals(ThemeMode.LIGHT, appearance.theme)
        assertEquals(100, appearance.homeBackgroundOpacity)
        assertEquals(100, appearance.drawerBackgroundOpacity)
        assertTrue(appearance.boldText)
        assertTrue(appearance.reduceAnimations)
    }

    @Test
    fun `an e-ink device can decline the preset and keeps the default appearance`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(device = palma2)
        var continued = false

        viewModel.onEinkPresetSelectedChange(false)
        viewModel.onContinue { continued = true }
        advanceUntilIdle()

        assertTrue(continued)
        assertEquals(AppearanceSettings(), appearanceSettings.appearance.value)
    }

    @Test
    fun `a standard device can opt into the preset`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(device = pixel)

        viewModel.onEinkPresetSelectedChange(true)
        viewModel.onContinue {}
        advanceUntilIdle()

        assertTrue(appearanceSettings.appearance.value.boldText)
        assertTrue(appearanceSettings.appearance.value.reduceAnimations)
    }
}
