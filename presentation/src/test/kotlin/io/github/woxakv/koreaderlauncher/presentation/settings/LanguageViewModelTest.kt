package io.github.woxakv.koreaderlauncher.presentation.settings

import app.cash.turbine.test
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageViewModelTest {

    private val stored = MutableStateFlow(AppLanguage.SYSTEM)
    private val repository = object : AppLanguageRepository {
        override val language = stored
        override suspend fun set(language: AppLanguage) {
            stored.value = language
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `choosing a language shows it as selected and stores it`() = runTest {
        val viewModel = LanguageViewModel(repository)
        viewModel.language.test {
            assertEquals(AppLanguage.SYSTEM, awaitItem())

            viewModel.onLanguageSelected(AppLanguage.FRENCH)

            assertEquals(AppLanguage.FRENCH, awaitItem())
            assertEquals(AppLanguage.FRENCH, stored.value)
        }
    }
}
