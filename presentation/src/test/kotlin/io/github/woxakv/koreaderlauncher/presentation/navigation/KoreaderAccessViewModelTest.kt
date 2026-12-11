package io.github.woxakv.koreaderlauncher.presentation.navigation

import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KoreaderAccessViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `access is unknown until read, and the empty state is not shown meanwhile`() {
        val viewModel = KoreaderAccessViewModel(HasKoreaderAccessUseCase(FakeStorageAccessRepository()))

        assertNull(viewModel.granted.value)
        assertFalse(viewModel.granted.value.needsKoreaderFolder())
    }

    @Test
    fun `without the KOReader folder the empty state is shown`() = runTest(testDispatcher) {
        val viewModel = KoreaderAccessViewModel(HasKoreaderAccessUseCase(FakeStorageAccessRepository()))

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(false, viewModel.granted.value)
        assertTrue(viewModel.granted.value.needsKoreaderFolder())
    }

    @Test
    fun `granting the folder later clears the empty state on the next read`() = runTest(testDispatcher) {
        val repository = FakeStorageAccessRepository()
        val viewModel = KoreaderAccessViewModel(HasKoreaderAccessUseCase(repository))
        viewModel.refresh()
        advanceUntilIdle()

        repository.grantAccess(StorageTarget.KOREADER, "content://tree/KOREADER")
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(true, viewModel.granted.value)
        assertFalse(viewModel.granted.value.needsKoreaderFolder())
    }
}
