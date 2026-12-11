package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ResolvedAccent
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentColorUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentModeUseCase
import io.github.woxakv.koreaderlauncher.presentation.FakeAppearanceSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccentSettingsViewModelTest {

    private class FakeSystemAccent(
        override val available: Boolean = true,
        private val light: Int? = 0x6750A4,
        private val dark: Int? = 0xD0BCFF,
    ) : SystemAccentSource {
        override fun systemColor(dark: Boolean): Int? = if (dark) this.dark else light
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val settings = FakeAppearanceSettingsRepository()
    private var system: SystemAccentSource = FakeSystemAccent()
    private val viewModel by lazy {
        AccentSettingsViewModel(settings, SetAccentModeUseCase(settings), SetAccentColorUseCase(settings), system)
    }

    private fun TestScope.observe() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        advanceUntilIdle()
        advanceUntilIdle()
    }

    private fun adjusted(color: Int, dark: Boolean = false): Int =
        (AccentResolver.resolve(AccentMode.CUSTOM, null, color, dark, true) as ResolvedAccent.Colour).color

    @Test
    fun `accent is off by default and all three modes are offered on Android 12 and up`() = runTest {
        observe()
        assertEquals(AccentMode.OFF, viewModel.state.value.mode)
        assertEquals(listOf(AccentMode.OFF, AccentMode.SYSTEM, AccentMode.CUSTOM), viewModel.state.value.modes)
    }

    @Test
    fun `System is hidden where dynamic colour does not exist`() = runTest {
        system = FakeSystemAccent(available = false, light = null, dark = null)
        observe()
        assertEquals(listOf(AccentMode.OFF, AccentMode.CUSTOM), viewModel.state.value.modes)
        assertNull(viewModel.state.value.systemPreview)
    }

    @Test
    fun `choosing a mode is stored`() = runTest {
        observe()
        viewModel.onModeSelected(AccentMode.SYSTEM)
        advanceUntilIdle()
        assertEquals(AccentMode.SYSTEM, settings.appearance.value.accentMode)
        assertEquals(AccentMode.SYSTEM, viewModel.state.value.mode)
    }

    @Test
    fun `System cannot be chosen where it is not offered`() = runTest {
        system = FakeSystemAccent(available = false)
        observe()
        viewModel.onModeSelected(AccentMode.SYSTEM)
        advanceUntilIdle()
        assertEquals(AccentMode.OFF, settings.appearance.value.accentMode)
    }

    @Test
    fun `System previews the adjusted system colour for the current theme`() = runTest {
        observe()
        assertEquals(adjusted(0x6750A4, dark = false), viewModel.state.value.systemPreview)
        viewModel.onDarkThemeChanged(true)
        advanceUntilIdle()
        assertEquals(adjusted(0xD0BCFF, dark = true), viewModel.state.value.systemPreview)
    }

    @Test
    fun `a pale system colour is shown darkened in Light`() = runTest {
        system = FakeSystemAccent(light = 0xFFEB3B)
        observe()
        val preview = viewModel.state.value.systemPreview!!
        assertTrue(AccentResolver.contrast(preview, 0xFFFFFF) >= 4.5)
    }

    @Test
    fun `there are eight swatches in the decided order`() = runTest {
        observe()
        assertEquals(
            listOf("Blue", "Teal", "Green", "Olive", "Orange", "Red", "Magenta", "Purple"),
            viewModel.state.value.swatches.map { it.name },
        )
    }

    @Test
    fun `every swatch is shown adjusted so it reads on paper`() = runTest {
        observe()
        viewModel.state.value.swatches.forEach {
            assertEquals(it.name, adjusted(it.color), it.shown)
            assertTrue(it.name, AccentResolver.contrast(it.shown, 0xFFFFFF) >= 4.5)
        }
    }

    @Test
    fun `swatches are lightened to read on ink in Dark`() = runTest {
        observe()
        viewModel.onDarkThemeChanged(true)
        advanceUntilIdle()
        viewModel.state.value.swatches.forEach {
            assertTrue(it.name, AccentResolver.contrast(it.shown, 0x000000) >= 4.5)
        }
    }

    @Test
    fun `picking a swatch stores its colour and marks it selected`() = runTest {
        observe()
        val teal = viewModel.state.value.swatches[1]
        viewModel.onColourChosen(teal.color)
        advanceUntilIdle()
        assertEquals(teal.color, settings.appearance.value.accentColor)
        assertEquals(listOf("Teal"), viewModel.state.value.swatches.filter { it.selected }.map { it.name })
    }

    @Test
    fun `choosing Custom with no colour yet starts from the first swatch`() = runTest {
        observe()
        viewModel.onModeSelected(AccentMode.CUSTOM)
        advanceUntilIdle()
        assertEquals(viewModel.state.value.swatches[0].color, settings.appearance.value.accentColor)
        assertEquals(AccentMode.CUSTOM, settings.appearance.value.accentMode)
    }

    @Test
    fun `choosing Custom keeps a colour picked earlier`() = runTest {
        settings.appearance.value = AppearanceSettings(accentColor = 0x123456)
        observe()
        viewModel.onModeSelected(AccentMode.CUSTOM)
        advanceUntilIdle()
        assertEquals(0x123456, settings.appearance.value.accentColor)
    }

    @Test
    fun `a colour chosen in the picker is stored and previewed adjusted`() = runTest {
        observe()
        viewModel.onColourChosen(0xFFFF99)
        advanceUntilIdle()
        assertEquals(0xFFFF99, settings.appearance.value.accentColor)
        assertEquals(0xFFFF99, viewModel.state.value.customColour)
        assertEquals(adjusted(0xFFFF99), viewModel.state.value.customPreview)
        assertTrue(AccentResolver.contrast(viewModel.state.value.customPreview!!, 0xFFFFFF) >= 4.5)
    }

    @Test
    fun `a colour that is not a swatch selects no swatch`() = runTest {
        settings.appearance.value = AppearanceSettings(accentColor = 0x0A0B0C)
        observe()
        assertFalse(viewModel.state.value.swatches.any { it.selected })
        assertEquals(0x0A0B0C, viewModel.state.value.customColour)
    }
}
