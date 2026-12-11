package io.github.woxakv.koreaderlauncher.domain.onboarding

import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.core.result.Try
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingTest {

    private class InMemorySettings : LauncherSettingsRepository {
        override val autoOpenKeyboard = MutableStateFlow(true)
        override suspend fun setAutoOpenKeyboard(enabled: Boolean) = Unit
        override val openSingleSearchMatch = MutableStateFlow(false)
        override suspend fun setOpenSingleSearchMatch(enabled: Boolean) = Unit
        override val drawerVerticalAlignment = MutableStateFlow(VerticalAlignment.TOP)
        override suspend fun setDrawerVerticalAlignment(alignment: VerticalAlignment) = Unit
        override val gridCellSizeDp = MutableStateFlow(48)
        override suspend fun setGridCellSizeDp(cellSizeDp: Int) = Unit
        override val navBar = MutableStateFlow(NavBarSettings())

        override suspend fun setNavBar(settings: NavBarSettings) {
            navBar.value = settings
        }

        override val pageMarginDp = MutableStateFlow(GridSettings.DEFAULT_PAGE_MARGIN_DP)

        override suspend fun setPageMarginDp(marginDp: Int) {
            pageMarginDp.value = GridSettings.coercePageMargin(marginDp)
        }

        override val learnedHomeGestures = MutableStateFlow(emptySet<HomeGesture>())

        override suspend fun setHomeGestureLearned(gesture: HomeGesture) {
            learnedHomeGestures.value += gesture
        }

        override val drawerIcons = MutableStateFlow(IconPosition.OFF)

        override suspend fun setDrawerIcons(position: IconPosition) {
            drawerIcons.value = position
        }

        override val showStatusBar = MutableStateFlow(false)
        override suspend fun setShowStatusBar(show: Boolean) = Unit
        override val onboardingCompleted = MutableStateFlow(false)
        override suspend fun setOnboardingCompleted() {
            onboardingCompleted.value = true
        }
    }

    private class Grants(var koreader: Boolean) : StorageAccessRepository {
        override suspend fun hasAccess(target: StorageTarget) = target == StorageTarget.KOREADER && koreader
        override suspend fun grantAccess(target: StorageTarget, treeUriString: String): Try<Unit> = error("unused")
        override suspend fun grantedTreeUriString(target: StorageTarget): String? = null
        override suspend fun revokeAccess(target: StorageTarget) = Unit
    }

    private val settings = InMemorySettings()
    private val grants = Grants(koreader = false)
    private val shouldShowOnboarding = ShouldShowOnboardingUseCase(settings, HasKoreaderAccessUseCase(grants))
    private val completeOnboarding = CompleteOnboardingUseCase(settings)

    @Test
    fun `a first launch shows onboarding`() = runTest {
        assertTrue(shouldShowOnboarding())
    }

    @Test
    fun `once completed, onboarding never shows again, even when the KOReader grant is lost`() = runTest {
        grants.koreader = true
        completeOnboarding()

        grants.koreader = false

        assertFalse(shouldShowOnboarding())
    }

    @Test
    fun `an install that was granted KOReader access before onboarding was remembered counts as onboarded`() = runTest {
        grants.koreader = true

        assertFalse(shouldShowOnboarding())
    }
}
