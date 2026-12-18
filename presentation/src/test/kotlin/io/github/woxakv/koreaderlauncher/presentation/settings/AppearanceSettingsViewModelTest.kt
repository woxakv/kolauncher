package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.appearance.SetDrawerTextUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.presentation.FakeCustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
import io.github.woxakv.koreaderlauncher.domain.appearance.SetRoleFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDefaultFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DeleteFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RenameFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AttachFontFileUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AddFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyAppearanceLookUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearancePreset
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundImageStore
import io.github.woxakv.koreaderlauncher.domain.appearance.ImportBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveAllBackgroundImagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SelectBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBackgroundRotationUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBoldTextUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetLabelAlignmentUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReduceAnimationsUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.PaperInk
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBorderWidthUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCornerRadiusUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCardFillUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetInkUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetTextSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes
import io.github.woxakv.koreaderlauncher.domain.appearance.SetPaperUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetSlideBetweenPagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetThemeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepDrawerBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepHomeBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepTextScaleUseCase
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.presentation.FakeAppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.testApplyEinkPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val appearanceSettings = FakeAppearanceSettingsRepository()
    private val fonts = FakeCustomFontStore()
    private var lastFontId = 0
    private val widgetsUsing = mutableMapOf<String, List<String>>()
    private val viewModel by lazy {
        AppearanceSettingsViewModel(
            appearanceSettings = appearanceSettings,
            setTheme = SetThemeUseCase(appearanceSettings),
            stepHomeBackgroundOpacity = StepHomeBackgroundOpacityUseCase(appearanceSettings),
            stepDrawerBackgroundOpacity = StepDrawerBackgroundOpacityUseCase(appearanceSettings),
            setBoldText = SetBoldTextUseCase(appearanceSettings),
            stepTextScale = StepTextScaleUseCase(appearanceSettings),
            setLabelAlignment = SetLabelAlignmentUseCase(appearanceSettings),
            setDrawerText = SetDrawerTextUseCase(appearanceSettings),
            setReduceAnimations = SetReduceAnimationsUseCase(appearanceSettings),
            setSlideBetweenPages = SetSlideBetweenPagesUseCase(appearanceSettings),
            setReadingTextSize = io.github.woxakv.koreaderlauncher.domain.appearance.SetReadingTextSizeUseCase(appearanceSettings),
            setPaper = SetPaperUseCase(appearanceSettings),
            setInk = SetInkUseCase(appearanceSettings),
            setCardFill = SetCardFillUseCase(appearanceSettings),
            setCornerRadius = SetCornerRadiusUseCase(appearanceSettings),
            setTextSize = SetTextSizeUseCase(appearanceSettings),
            setBorderWidth = SetBorderWidthUseCase(appearanceSettings),
            addFont = AddFontUseCase(appearanceSettings, fonts) { "font-${++lastFontId}" },
            attachFontFile = AttachFontFileUseCase(appearanceSettings, fonts),
            renameFont = RenameFontUseCase(appearanceSettings),
            deleteFont = DeleteFontUseCase(appearanceSettings, fonts),
            setDefaultFont = SetDefaultFontUseCase(appearanceSettings),
            setRoleFont = SetRoleFontUseCase(appearanceSettings),
            fontStore = fonts,
            fontWidgets = { id -> widgetsUsing[id].orEmpty() },
            names = io.github.woxakv.koreaderlauncher.presentation.language.FakeScreenNames,
            applyEinkPreset = testApplyEinkPreset(appearanceSettings),
            importBackgroundImage = ImportBackgroundImageUseCase(appearanceSettings, noImages),
            removeBackgroundImage = RemoveBackgroundImageUseCase(appearanceSettings, noImages),
            removeAllBackgroundImages = RemoveAllBackgroundImagesUseCase(appearanceSettings, noImages),
            selectBackgroundImage = SelectBackgroundImageUseCase(appearanceSettings),
            setBackgroundRotation = SetBackgroundRotationUseCase(appearanceSettings, testTime),
            applyLook = ApplyAppearanceLookUseCase(appearanceSettings),
            setShadow = io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowUseCase(appearanceSettings),
            setShadowStyle = io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowStyleUseCase(appearanceSettings),
            saveCurrentLook = io.github.woxakv.koreaderlauncher.domain.appearance.SaveCurrentLookUseCase(appearanceSettings),
            deleteSavedPreset = io.github.woxakv.koreaderlauncher.domain.appearance.DeleteSavedPresetUseCase(appearanceSettings),
        )
    }

    private fun TestScope.observe() {
        backgroundScope.launch { viewModel.appearance.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `tapping a Background picture makes it current, and removing one or all updates the list`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(
            backgroundImage = "a",
            backgroundImages = listOf("a", "b", "c"),
            homeBackgroundOpacity = 0,
        )
        observe()

        viewModel.onSelectBackgroundImage("b")
        advanceUntilIdle()
        assertEquals("b", viewModel.appearance.value.backgroundImage)

        viewModel.onRemoveBackgroundImage("b")
        advanceUntilIdle()
        assertEquals(listOf("a", "c"), viewModel.appearance.value.backgroundImages)
        assertEquals("c", viewModel.appearance.value.backgroundImage)

        viewModel.onRemoveAllBackgroundImages()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), viewModel.appearance.value.backgroundImages)
        assertEquals(null, viewModel.appearance.value.backgroundImage)
    }

    @Test
    fun `the Rotation interval is typed in hours, a comma counts, and a bad one is refused and keeps the last good one`() = runTest {
        observe()

        viewModel.onRotationIntervalTyped("0,5")
        advanceUntilIdle()
        assertEquals(0.5, viewModel.appearance.value.backgroundRotation.intervalHours, 0.0)
        assertFalse(viewModel.intervalInvalid.value)

        for (bad in listOf("", "abc", "0.01", "721")) {
            viewModel.onRotationIntervalTyped(bad)
            advanceUntilIdle()
            assertTrue(bad, viewModel.intervalInvalid.value)
            assertEquals(0.5, viewModel.appearance.value.backgroundRotation.intervalHours, 0.0)
        }

        viewModel.onRotationEnabledChange(true)
        viewModel.onRotationOrderChange(RotationOrder.RANDOM)
        advanceUntilIdle()
        viewModel.onRotationEnabledChange(false)
        advanceUntilIdle()
        assertEquals(false, viewModel.appearance.value.backgroundRotation.enabled)
        assertEquals(RotationOrder.RANDOM, viewModel.appearance.value.backgroundRotation.order)
        assertEquals(0.5, viewModel.appearance.value.backgroundRotation.intervalHours, 0.0)
    }

    @Test
    fun `applying a preset can be undone`() = runTest {
        observe()
        viewModel.onApplyPreset(AppearancePreset.SOFT)
        advanceUntilIdle()
        assertEquals(AppearancePreset.SOFT, AppearancePreset.matching(viewModel.appearance.value))

        viewModel.onUndoPreset()
        advanceUntilIdle()
        assertEquals(null, AppearancePreset.matching(viewModel.appearance.value))
        assertEquals(8, viewModel.appearance.value.cornerRadiusDp)
    }

    @Test
    fun `a saved look brings back its shadow style and a preset's undo restores the one before`() = runTest {
        observe()
        viewModel.onShadowStep(2)
        viewModel.onShadowOffsetXStep(4)
        viewModel.onShadowOffsetYStep(4)
        viewModel.onShadowBlurStep(-2)
        viewModel.onShadowBlurStep(-2)
        viewModel.onShadowColorPicked(0x222222)
        advanceUntilIdle()
        val hard = ShadowStyle(offsetXDp = 4, offsetYDp = 4, blurDp = 0, color = 0x222222)
        assertEquals(hard, viewModel.appearance.value.shadowStyle)

        viewModel.onSaveCurrentLook("Hard")
        advanceUntilIdle()
        val saved = viewModel.appearance.value.savedPresets.single()

        viewModel.onApplyPreset(AppearancePreset.EINK)
        advanceUntilIdle()
        assertTrue(viewModel.appearance.value.shadowStyle.isDefault)

        viewModel.onApplySavedPreset(saved)
        advanceUntilIdle()
        assertEquals(hard, viewModel.appearance.value.shadowStyle)

        viewModel.onApplyPreset(AppearancePreset.SOFT)
        advanceUntilIdle()
        viewModel.onUndoPreset()
        advanceUntilIdle()
        assertEquals(hard, viewModel.appearance.value.shadowStyle)
    }

    @Test
    fun `a saved look can be applied again and deleted`() = runTest {
        observe()
        viewModel.onApplyPreset(AppearancePreset.SOFT)
        viewModel.onShadowStep(1)
        advanceUntilIdle()
        viewModel.onSaveCurrentLook("Mine")
        advanceUntilIdle()
        val saved = viewModel.appearance.value.savedPresets.single()
        assertEquals("Mine", saved.name)
        assertEquals(5, saved.look.shadowDp)

        viewModel.onApplyPreset(AppearancePreset.EINK)
        advanceUntilIdle()
        assertEquals(0, viewModel.appearance.value.shadowDp)
        viewModel.onApplySavedPreset(saved)
        advanceUntilIdle()
        assertEquals(5, viewModel.appearance.value.shadowDp)

        viewModel.onDeleteSavedPreset(saved.id)
        advanceUntilIdle()
        assertEquals(emptyList<Any>(), viewModel.appearance.value.savedPresets)
    }

    @Test
    fun `the theme choice is stored`() = runTest {
        observe()
        assertEquals(ThemeMode.LIGHT, viewModel.appearance.value.theme)

        viewModel.onThemeSelected(ThemeMode.DARK)
        advanceUntilIdle()
        assertEquals(ThemeMode.DARK, appearanceSettings.appearance.value.theme)
        assertEquals(ThemeMode.DARK, viewModel.appearance.value.theme)

        viewModel.onThemeSelected(ThemeMode.FOLLOW_SYSTEM)
        advanceUntilIdle()
        assertEquals(ThemeMode.FOLLOW_SYSTEM, appearanceSettings.appearance.value.theme)
    }

    @Test
    fun `background opacity steps by ten percent between see-through and solid`() = runTest {
        observe()
        assertEquals(100, viewModel.appearance.value.homeBackgroundOpacity)

        viewModel.onHomeBackgroundOpacityStep(-3)
        advanceUntilIdle()
        assertEquals(70, appearanceSettings.appearance.value.homeBackgroundOpacity)

        viewModel.onHomeBackgroundOpacityStep(-20)
        advanceUntilIdle()
        assertEquals(0, appearanceSettings.appearance.value.homeBackgroundOpacity)

        viewModel.onHomeBackgroundOpacityStep(+20)
        advanceUntilIdle()
        assertEquals(100, appearanceSettings.appearance.value.homeBackgroundOpacity)
    }

    @Test
    fun `bold text is stored`() = runTest {
        viewModel.onBoldTextChange(true)
        advanceUntilIdle()
        assertTrue(appearanceSettings.appearance.value.boldText)

        viewModel.onBoldTextChange(false)
        advanceUntilIdle()
        assertFalse(appearanceSettings.appearance.value.boldText)
    }

    @Test
    fun `text size steps by a tenth within range`() = runTest {
        viewModel.onTextScaleStep(+2)
        advanceUntilIdle()
        assertEquals(1.2f, appearanceSettings.appearance.value.textScale)

        repeat(20) { viewModel.onTextScaleStep(-1); advanceUntilIdle() }
        assertEquals(AppearanceSettings.MIN_TEXT_SCALE, appearanceSettings.appearance.value.textScale)
    }

    @Test
    fun `label alignment is stored`() = runTest {
        viewModel.onLabelAlignmentSelected(HorizontalAlignment.CENTER)
        advanceUntilIdle()
        assertEquals(HorizontalAlignment.CENTER, appearanceSettings.appearance.value.labelAlignment)
    }

    @Test
    fun `reduce animations is stored`() = runTest {
        viewModel.onReduceAnimationsChange(true)
        advanceUntilIdle()
        assertTrue(appearanceSettings.appearance.value.reduceAnimations)
    }

    @Test
    fun `slide between pages is stored and leaves reduce animations alone`() = runTest {
        viewModel.onReduceAnimationsChange(true)
        viewModel.onSlideBetweenPagesChange(true)
        advanceUntilIdle()
        assertTrue(appearanceSettings.appearance.value.slideBetweenPages)
        assertTrue(appearanceSettings.appearance.value.reduceAnimations)
    }

    @Test
    fun `reading text size is stored`() = runTest {
        viewModel.onReadingTextSizeSelected(io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize.EXTRA_LARGE)
        advanceUntilIdle()
        assertEquals(
            io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize.EXTRA_LARGE,
            appearanceSettings.appearance.value.readingTextSize,
        )
    }

    @Test
    fun `paper and ink are stored per theme and can be reset`() = runTest {
        viewModel.onPaperChange(dark = false, color = 0xF4ECD8)
        viewModel.onInkChange(dark = true, color = 0xE8E8E8)
        advanceUntilIdle()
        assertEquals(0xF4ECD8, appearanceSettings.appearance.value.lightPaper)
        assertEquals(0xE8E8E8, appearanceSettings.appearance.value.darkInk)
        assertEquals(null, appearanceSettings.appearance.value.darkPaper)

        viewModel.onPaperChange(dark = false, color = null)
        advanceUntilIdle()
        assertEquals(null, appearanceSettings.appearance.value.lightPaper)
    }

    @Test
    fun `card fill is stored per theme and can be reset to paper`() = runTest {
        viewModel.onCardFillChange(dark = false, color = 0xEFE8D2)
        advanceUntilIdle()
        assertEquals(0xEFE8D2, appearanceSettings.appearance.value.lightCardFill)
        assertEquals(null, appearanceSettings.appearance.value.darkCardFill)

        viewModel.onCardFillChange(dark = false, color = null)
        advanceUntilIdle()
        assertEquals(null, appearanceSettings.appearance.value.lightCardFill)
    }

    @Test
    fun `fixing the card contrast makes the ink read on the card and on the paper`() = runTest {
        viewModel.onCardFillChange(dark = false, color = 0xD8C9A3)
        viewModel.onInkChange(dark = false, color = 0x888888)
        advanceUntilIdle()

        viewModel.onFixCardContrast(dark = false)
        advanceUntilIdle()

        val s = appearanceSettings.appearance.value
        assertTrue(PaperInk.isReadable(0xD8C9A3, s.lightInk!!))
        assertTrue(PaperInk.isReadable(0xFFFFFF, s.lightInk!!))
    }

    @Test
    fun `fixing the contrast moves only the ink until it reads`() = runTest {
        viewModel.onInkChange(dark = false, color = 0xBBBBBB)
        advanceUntilIdle()

        viewModel.onFixContrast(dark = false)
        advanceUntilIdle()

        val settings = appearanceSettings.appearance.value
        assertTrue(PaperInk.isReadable(0xFFFFFF, settings.lightInk!!))
        assertEquals(null, settings.lightPaper)
    }

    @Test
    fun `corner radius and border width step within their ranges`() = runTest {
        viewModel.onCornerRadiusStep(+4)
        viewModel.onBorderWidthStep(+1)
        advanceUntilIdle()
        assertEquals(12, appearanceSettings.appearance.value.cornerRadiusDp)
        assertEquals(2, appearanceSettings.appearance.value.borderWidthDp)

        repeat(40) { viewModel.onCornerRadiusStep(+1); viewModel.onBorderWidthStep(-1); advanceUntilIdle() }
        assertEquals(AppearanceSettings.MAX_CORNER_RADIUS, appearanceSettings.appearance.value.cornerRadiusDp)
        assertEquals(AppearanceSettings.MIN_BORDER_WIDTH, appearanceSettings.appearance.value.borderWidthDp)
    }

    @Test
    fun `each text role steps on its own within 14 to 40 sp`() = runTest {
        viewModel.onTextSizeStep(TextRole.SCREEN_TITLE, +4)
        viewModel.onTextSizeStep(TextRole.CAPTION, -5)
        advanceUntilIdle()
        val sizes = appearanceSettings.appearance.value.textSizes
        assertEquals(32, sizes.screenTitle)
        assertEquals(14, sizes.caption)
        assertEquals(18, sizes.body)

        repeat(40) { viewModel.onTextSizeStep(TextRole.BODY, +1); advanceUntilIdle() }
        assertEquals(40, appearanceSettings.appearance.value.textSizes.body)
    }

    @Test
    fun `resetting the design tokens restores 8dp corners and a 1dp border`() = runTest {
        viewModel.onCornerRadiusStep(+10)
        viewModel.onBorderWidthStep(+3)
        advanceUntilIdle()

        viewModel.onTextSizeStep(TextRole.BODY, +6)
        advanceUntilIdle()

        viewModel.onResetDesignTokens()
        advanceUntilIdle()

        assertEquals(TextSizes(), appearanceSettings.appearance.value.textSizes)
        assertEquals(8, appearanceSettings.appearance.value.cornerRadiusDp)
        assertEquals(1, appearanceSettings.appearance.value.borderWidthDp)
    }

    @Test
    fun `resetting the Design tokens puts the shadow back to the soft default`() = runTest {
        observe()
        viewModel.onShadowStep(3)
        viewModel.onShadowOffsetXStep(5)
        viewModel.onShadowColorPicked(0x112233)
        advanceUntilIdle()

        viewModel.onResetDesignTokens()
        advanceUntilIdle()

        assertEquals(0, appearanceSettings.appearance.value.shadowDp)
        assertTrue(appearanceSettings.appearance.value.shadowStyle.isDefault)
    }

    private val literata = FontSettings(listOf(CustomFont("a", "Literata")), default = FontRef.Added("a"))

    private val storedFonts get() = appearanceSettings.appearance.value.fonts

    @Test
    fun `an added font is listed under its file name and offered for naming`() = runTest {
        fonts.nextImport = "Literata.ttf"

        viewModel.onFontPicked("content://fonts/literata")
        advanceUntilIdle()

        assertEquals(listOf(CustomFont("font-1", "Literata")), storedFonts.fonts)
        assertEquals(FontRef.System, storedFonts.default)
        assertEquals("font-1", viewModel.fontToName.value)
        assertFalse(viewModel.fontRejected.value)

        viewModel.onRenameFont("font-1", "Reading")
        advanceUntilIdle()
        assertEquals("Reading", storedFonts.fonts.single().name)
        assertNull(viewModel.fontToName.value)
    }

    @Test
    fun `a file that is not a font is rejected and nothing is added`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(fonts = literata)
        fonts.nextImport = null

        viewModel.onFontPicked("content://docs/notes.pdf")
        advanceUntilIdle()

        assertEquals(literata, storedFonts)
        assertTrue(viewModel.fontRejected.value)
    }

    @Test
    fun `a listed font without a file is marked missing and takes a file of its name`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(fonts = literata)
        backgroundScope.launch { viewModel.missingFonts.collect {} }
        runCurrent()
        advanceUntilIdle()
        assertEquals(setOf("a"), viewModel.missingFonts.value)

        fonts.nextImport = "literata.otf"
        viewModel.onFontPicked("content://fonts/literata")
        advanceUntilIdle()

        assertEquals(listOf("a"), storedFonts.fonts.map { it.id })
        assertEquals(emptySet<String>(), viewModel.missingFonts.value)
    }

    @Test
    fun `the Default and a role can be given a font, and a role can follow the Default again`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(fonts = literata)

        viewModel.onDefaultFontSelected(FontRef.System)
        viewModel.onRoleFontSelected(TextRole.QUOTE, FontRef.Added("a"))
        advanceUntilIdle()
        assertEquals(FontRef.System, storedFonts.default)
        assertEquals(mapOf(TextRole.QUOTE to FontRef.Added("a")), storedFonts.roles)

        viewModel.onRoleFontSelected(TextRole.QUOTE, null)
        advanceUntilIdle()
        assertTrue(storedFonts.roles.isEmpty())
    }

    @Test
    fun `deleting a font first says where it is used`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(
            fonts = literata.withRole(TextRole.QUOTE, FontRef.Added("a")),
        )
        fonts.files["a"] = java.io.File("a")
        widgetsUsing["a"] = listOf("Bookshelf widget")

        viewModel.onAskDeleteFont("a")
        advanceUntilIdle()

        assertEquals(
            DeleteFontRequest("a", "Literata", listOf("Default font", "Quote", "Bookshelf widget")),
            viewModel.deleteRequest.value,
        )
        assertEquals(1, storedFonts.fonts.size)

        viewModel.onConfirmDeleteFont()
        advanceUntilIdle()
        assertEquals(FontSettings(), storedFonts)
        assertTrue(fonts.files.isEmpty())
        assertNull(viewModel.deleteRequest.value)
    }

    @Test
    fun `deleting the app drawer's font says so`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(
            fonts = literata.withRole(TextRole.QUOTE, null).copy(default = FontRef.System),
            drawerText = DrawerText(FontRef.Added("a")),
        )

        viewModel.onAskDeleteFont("a")
        advanceUntilIdle()

        assertEquals(listOf("App drawer"), viewModel.deleteRequest.value?.places)
    }

    @Test
    fun `Apply E-ink preset sets its four settings and keeps the rest`() = runTest {
        appearanceSettings.appearance.value = AppearanceSettings(
            theme = ThemeMode.DARK,
            homeBackgroundOpacity = 30,
            drawerBackgroundOpacity = 20,
            fonts = FontSettings(listOf(CustomFont("a", "Literata"))),
            textScale = 1.3f,
            labelAlignment = HorizontalAlignment.END,
        )

        viewModel.onApplyEinkPreset()
        advanceUntilIdle()

        assertEquals(
            AppearanceSettings(
                theme = ThemeMode.LIGHT,
                homeBackgroundOpacity = 100,
                drawerBackgroundOpacity = 100,
                fonts = FontSettings(listOf(CustomFont("a", "Literata"))),
                boldText = true,
                textScale = 1.3f,
                labelAlignment = HorizontalAlignment.END,
                reduceAnimations = true,
            ),
            appearanceSettings.appearance.value,
        )
    }

    @Test
    fun `the Home and App drawer opacities step on their own`() = runTest {
        viewModel.onHomeBackgroundOpacityStep(-3)
        viewModel.onDrawerBackgroundOpacityStep(-6)
        advanceUntilIdle()

        assertEquals(70, appearanceSettings.appearance.value.homeBackgroundOpacity)
        assertEquals(40, appearanceSettings.appearance.value.drawerBackgroundOpacity)
    }

    @Test
    fun `every setting the E-ink preset wrote can be changed afterwards`() = runTest {
        viewModel.onApplyEinkPreset()
        advanceUntilIdle()

        viewModel.onThemeSelected(ThemeMode.DARK)
        viewModel.onHomeBackgroundOpacityStep(-5)
        viewModel.onBoldTextChange(false)
        viewModel.onReduceAnimationsChange(false)
        advanceUntilIdle()

        val appearance = appearanceSettings.appearance.value
        assertEquals(ThemeMode.DARK, appearance.theme)
        assertEquals(50, appearance.homeBackgroundOpacity)
        assertFalse(appearance.boldText)
        assertFalse(appearance.reduceAnimations)
    }
}

private val testTime = object : io.github.woxakv.koreaderlauncher.core.time.TimeProvider {
    override fun now(): java.time.Instant = java.time.Instant.ofEpochMilli(1_000_000)
    override fun zone(): java.time.ZoneId = java.time.ZoneId.of("UTC")
}

private val noImages = object : BackgroundImageStore {
    override suspend fun import(uri: String): String? = null
    override suspend fun delete(name: String) {}
    override suspend fun clear() {}
    override suspend fun file(name: String): java.io.File? = null
}
