package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.FakeScreenNames
import io.github.woxakv.koreaderlauncher.domain.apps.AppCatalog
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.presentation.FakeAppOverridesRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeInstalledAppsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakePinnedShortcutsRepository
import io.github.woxakv.koreaderlauncher.presentation.installedApp
import io.github.woxakv.koreaderlauncher.presentation.pinnedShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
class GestureTargetPickerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val camera = installedApp("Camera")
    private val secret = installedApp("Secret")
    private val article = pinnedShortcut("Article")
    private val overrides = FakeAppOverridesRepository()
    private val catalog = AppCatalog(FakeInstalledAppsRepository(listOf(camera, secret)), overrides)
    private val shortcuts = FakePinnedShortcutsRepository(listOf(article))

    @Test
    fun `lists visible apps and pinned shortcuts together, alphabetically and searchable`() = runTest(testDispatcher) {
        overrides.setHidden(secret.id, hidden = true)
        val viewModel = GestureTargetPickerViewModel(catalog, shortcuts, NoFolders, FakeScreenNames)
        backgroundScope.launch { viewModel.options.collect {} }
        advanceUntilIdle()

        assertEquals(
            listOf(GestureTarget.Shortcut(article.id), GestureTarget.App(camera.id), GestureTarget.Screen(NavTab.SETTINGS)),
            viewModel.options.value.map { it.target },
        )

        viewModel.onQueryChange("cam")
        advanceUntilIdle()
        assertEquals(listOf("Camera"), viewModel.options.value.map { it.label })
    }
}

/** No Books or KOReader folder chosen: only Settings is on offer as a screen. */
private object NoFolders : StorageAccessRepository {
    override suspend fun hasAccess(target: StorageTarget) = false
    override suspend fun grantAccess(target: StorageTarget, treeUriString: String): io.github.woxakv.koreaderlauncher.core.result.Try<Unit> = error("unused")
    override suspend fun grantedTreeUriString(target: StorageTarget): String? = null
    override suspend fun revokeAccess(target: StorageTarget) = Unit
}
