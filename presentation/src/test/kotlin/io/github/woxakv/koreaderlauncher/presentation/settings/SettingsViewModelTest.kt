package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GrantKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeBooksAccessUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.RevokeKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.presentation.FakeLauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.FakeStorageAccessRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private object NoOpWidgetRefreshScheduler : WidgetRefreshScheduler {
        override fun schedulePeriodicRefresh() = Unit
        override fun refreshWordOfTheDay() = Unit
        override fun requestLibraryScan() = Unit
        override fun requestImmediateRefresh() = Unit
    }

    private fun buildViewModel(
        repository: FakeStorageAccessRepository,
        launcherSettings: FakeLauncherSettingsRepository = FakeLauncherSettingsRepository(),
        scheduler: WidgetRefreshScheduler = NoOpWidgetRefreshScheduler,
    ) = SettingsViewModel(
        hasKoreaderAccess = HasKoreaderAccessUseCase(repository),
        grantKoreaderAccess = GrantKoreaderAccessUseCase(repository),
        revokeKoreaderAccess = RevokeKoreaderAccessUseCase(repository),
        hasBooksAccess = HasBooksAccessUseCase(repository),
        grantBooksAccess = GrantBooksAccessUseCase(repository),
        revokeBooksAccess = RevokeBooksAccessUseCase(repository),
        widgetRefreshScheduler = scheduler,
        launcherSettings = launcherSettings,
    )

    @Test
    fun `shows which Reading source folders are granted`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(FakeStorageAccessRepository(StorageTarget.KOREADER))
        advanceUntilIdle()

        assertEquals(
            mapOf(
                StorageTarget.KOREADER to true,
                StorageTarget.BOOKS to false,
            ),
            viewModel.state.value.grants,
        )
    }

    @Test
    fun `revokes the KOReader grant`() = runTest(testDispatcher) {
        val repository = FakeStorageAccessRepository(StorageTarget.KOREADER, StorageTarget.BOOKS)
        val viewModel = buildViewModel(repository)
        advanceUntilIdle()

        viewModel.onRevoke(StorageTarget.KOREADER)
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.grants[StorageTarget.KOREADER])
        assertEquals(true, viewModel.state.value.grants[StorageTarget.BOOKS])
        assertFalse(repository.hasAccess(StorageTarget.KOREADER))
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `granting a folder marks it granted and clears an earlier error`() = runTest(testDispatcher) {
        val viewModel = buildViewModel(FakeStorageAccessRepository(StorageTarget.KOREADER))
        advanceUntilIdle()
        viewModel.onRevoke(StorageTarget.KOREADER)
        advanceUntilIdle()

        viewModel.onTreeSelected(StorageTarget.BOOKS, "content://tree/books")
        advanceUntilIdle()

        assertEquals(true, viewModel.state.value.grants[StorageTarget.BOOKS])
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `shows and changes whether the app drawer opens the keyboard`() = runTest(testDispatcher) {
        val launcherSettings = FakeLauncherSettingsRepository(autoOpenKeyboard = true)
        val viewModel = buildViewModel(FakeStorageAccessRepository(StorageTarget.KOREADER), launcherSettings = launcherSettings)
        backgroundScope.launch { viewModel.autoOpenKeyboard.collect {} }
        advanceUntilIdle()
        assertTrue(viewModel.autoOpenKeyboard.value)

        viewModel.onAutoOpenKeyboardChange(false)
        advanceUntilIdle()

        assertFalse(launcherSettings.autoOpenKeyboard.value)
        assertFalse(viewModel.autoOpenKeyboard.value)
    }

    private class CountingScheduler : WidgetRefreshScheduler {
        var refreshes = 0
        override fun schedulePeriodicRefresh() = Unit
        override fun refreshWordOfTheDay() = Unit
        override fun requestLibraryScan() = Unit
        override fun requestImmediateRefresh() {
            refreshes++
        }
    }

    @Test
    fun `granting or removing Books or KOReader access refreshes the Reading widgets`() = runTest(testDispatcher) {
        val scheduler = CountingScheduler()
        val viewModel = buildViewModel(FakeStorageAccessRepository(), scheduler = scheduler)
        advanceUntilIdle()

        val changes = listOf<() -> Unit>(
            { viewModel.onTreeSelected(StorageTarget.BOOKS, "content://tree/books") },
            { viewModel.onTreeSelected(StorageTarget.KOREADER, "content://tree/koreader") },
            { viewModel.onRevoke(StorageTarget.BOOKS) },
            { viewModel.onRevoke(StorageTarget.KOREADER) },
        )
        changes.forEachIndexed { index, change ->
            change()
            advanceUntilIdle()
            assertEquals(index + 1, scheduler.refreshes)
        }
    }
}
