package io.github.woxakv.koreaderlauncher.presentation.appearance

import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundImageStore
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.presentation.FakeAppearanceSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherAppearanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val storedFont = File("/app/files/custom_font")
    private val appearanceSettings = FakeAppearanceSettingsRepository()
    private val fonts = object : CustomFontStore {
        override suspend fun import(uri: String): String? = null
        override suspend fun clear() {}
        override suspend fun storedFontFile(): File = storedFont
    }
    private val images = object : BackgroundImageStore {
        override suspend fun import(uri: String): String? = null
        override suspend fun clear() {}
        override suspend fun file(name: String): File = File("/app/files", name)
    }
    private val noSystemAccent = object : io.github.woxakv.koreaderlauncher.presentation.settings.SystemAccentSource {
        override val available = false
        override fun systemColor(dark: Boolean): Int? = null
    }
    private val viewModel by lazy { LauncherAppearanceViewModel(appearanceSettings, fonts, images, noSystemAccent) }

    @Test
    fun `nothing is drawn until the settings are read`() {
        assertNull(viewModel.appearance.value)
    }

    @Test
    fun `the stored settings are applied, with the system font when none is picked`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(theme = ThemeMode.DARK)
        viewModel
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.appearance.value?.settings?.theme)
        assertNull(viewModel.appearance.value?.fontFile)
    }

    @Test
    fun `a picked font is loaded from the stored copy`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(customFontName = "Literata.ttf")
        viewModel
        advanceUntilIdle()

        assertEquals(storedFont, viewModel.appearance.value?.fontFile)

        appearanceSettings.appearance.value = AppearanceSettings(customFontName = null)
        advanceUntilIdle()
        assertNull(viewModel.appearance.value?.fontFile)
    }
}
