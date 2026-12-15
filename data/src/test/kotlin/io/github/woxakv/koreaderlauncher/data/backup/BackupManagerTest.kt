package io.github.woxakv.koreaderlauncher.data.backup

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.backup.BackupImportResult
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupManagerTest {

    private val appearance = FakeAppearance()
    private val gestures = FakeGestures()
    private val pages = FakePages()
    private val fonts = FakeFonts()
    private val released = mutableListOf<Int>()
    private val backup = BackupManagerImpl(appearance, gestures, pages, fonts) { released += it }

    private val calendar = AppId("org.example.calendar", "org.example.calendar.Main", 0L)

    private fun setUpSettings() {
        appearance.state.value = AppearanceSettings(
            theme = ThemeMode.DARK,
            homeBackgroundOpacity = 40,
            drawerBackgroundOpacity = 70,
            customFontName = "Literata.ttf",
            boldText = true,
            textScale = 1.3f,
            labelAlignment = HorizontalAlignment.CENTER,
            reduceAnimations = true,
            slideBetweenPages = true,
            readingTextSize = io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize.LARGE,
            lightPaper = 0xF4ECD8,
            lightInk = 0x222222,
            darkPaper = 0x101820,
            darkInk = 0xE8E8E8,
            lightCardFill = 0xEFE8D2,
            darkCardFill = 0x1B2530,
            textSizes = TextSizes(screenTitle = 32, caption = 15),
            cornerRadiusDp = 16,
            borderWidthDp = 2,
            shadowDp = 3,
            shadowStyle = io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle(4, 5, 0, 0x222222),
            backgroundImage = "picture.png",
            accentMode = AccentMode.CUSTOM,
            accentColor = 0x1A73E8,
        )
        gestures.state.value = GestureBindings(
            swipeLeft = GestureTarget.App(calendar),
            swipeRight = GestureTarget.Shortcut(ShortcutId("org.example.mail", "compose", 0L)),
            swipeDown = SwipeDownAction.SEARCH,
            doubleTapToLock = true,
            volumeKeys = true,
            volumeKeysReversed = true,
        )
        pages.state.value = PageLayout(
            pages = listOf(
                Page(
                    "home", "Home",
                    listOf(
                        PageItem("c", 1, 2, 4, 2, 3, LauncherWidget.Clock(HorizontalAlignment.END, calendar, showDate = true)),
                        PageItem("l", 0, 5, 4, 4, 0, LauncherWidget.AppList(slots = listOf(io.github.woxakv.koreaderlauncher.domain.page.AppSlot(calendar, "Cal")))),
                        PageItem("h", 0, 9, 4, 4, 0, HostedWidget(77, WidgetProvider("org.example.w", "org.example.w.Provider", 0L))),
                    ),
                ),
                Page("second", "Second"),
            ),
            grid = GridSpec(8, 14, 48),
            currentPageId = "second",
        )
    }

    private fun withoutHosted(layout: PageLayout) =
        layout.copy(pages = layout.pages.map { page -> page.copy(items = page.items.filter { it.widget !is HostedWidget }) })

    @Test
    fun `exporting then importing restores appearance, gestures and Pages`() = runTest {
        setUpSettings()
        val exported = setUpAndExport()
        val before = Triple(appearance.state.value, gestures.state.value, pages.state.value)

        appearance.state.value = AppearanceSettings()
        gestures.state.value = GestureBindings()
        pages.state.value = PageLayout.firstLaunch()
        val result = backup.import(exported)

        assertEquals(BackupImportResult.Restored(fontToChooseAgain = "Literata.ttf"), result)
        assertEquals(before.first.copy(backgroundImage = null, customFontName = null), appearance.state.value)
        assertEquals(before.second, gestures.state.value)
        assertEquals(withoutHosted(before.third), pages.state.value)
    }

    private suspend fun setUpAndExport() = backup.export()

    @Test
    fun `the Backup file holds no Hosted widgets`() = runTest {
        setUpSettings()

        val exported = backup.export()

        assertFalse(exported.contains("hosted"))
        assertFalse(exported.contains("org.example.w.Provider"))
    }

    @Test
    fun `the Backup file leaves out the background picture`() = runTest {
        setUpSettings()

        assertFalse(backup.export().contains("picture.png"))
    }

    @Test
    fun `importing leaves the Hosted widgets on this device's Pages as they are`() = runTest {
        setUpSettings()
        val exported = backup.export()
        val hosted = pages.state.value.pages.first().items.single { it.widget is HostedWidget }

        backup.import(exported)

        val home = pages.state.value.pages.first { it.id == "home" }
        assertEquals(hosted, home.items.last())
        assertEquals(1, home.items.count { it.widget is HostedWidget })
        assertTrue(released.isEmpty())
    }

    @Test
    fun `a Hosted widget stays on its page even when the Backup changed that page`() = runTest {
        setUpSettings()
        val exported = backup.export()
        pages.state.value = pages.state.value.copy(
            pages = pages.state.value.pages.map { page ->
                if (page.id == "home") page.copy(items = page.items.filter { it.widget is HostedWidget }) else page
            },
        )

        backup.import(exported)

        val home = pages.state.value.pages.first { it.id == "home" }
        assertEquals(listOf("c", "l", "h"), home.items.map { it.id })
        assertTrue(released.isEmpty())
    }

    @Test
    fun `a Hosted widget on a page the Backup does not have is dropped and freed`() = runTest {
        setUpSettings()
        val exported = backup.export()
        val extra = PageItem("x", 0, 0, 2, 2, 0, HostedWidget(88, WidgetProvider("org.example.x", "org.example.x.Provider", 0L)))
        pages.state.value = pages.state.value.copy(
            pages = pages.state.value.pages + Page("gone", "Gone", listOf(extra)),
        )

        backup.import(exported)

        assertFalse(pages.state.value.pages.any { it.id == "gone" })
        assertEquals(listOf(88), released)
    }

    @Test
    fun `an imported font name is dropped when there is no font file, so the system font is used`() = runTest {
        setUpSettings()
        val exported = backup.export()

        backup.import(exported)

        assertEquals(null, appearance.state.value.customFontName)
    }

    @Test
    fun `an unrelated file changes nothing and is not a Backup`() = runTest {
        setUpSettings()
        val before = Triple(appearance.state.value, gestures.state.value, pages.state.value)

        for (text in listOf("", "not json", "[1,2]", """{"hello":"world"}""", """{"app":"Other","version":1}""")) {
            assertEquals(text, BackupImportResult.NotABackup, backup.import(text))
        }

        assertEquals(before, Triple(appearance.state.value, gestures.state.value, pages.state.value))
        assertTrue(released.isEmpty())
    }

    @Test
    fun `a damaged Backup changes nothing`() = runTest {
        setUpSettings()
        val before = Triple(appearance.state.value, gestures.state.value, pages.state.value)
        val damaged = listOf(
            """{"app":"KoLauncher","version":1}""",
            """{"app":"KoLauncher","version":1,"appearance":{"theme":"PURPLE"},"gestures":{},"pages":{"pages":[]}}""",
            """{"app":"KoLauncher","version":1,"appearance":{},"gestures":{"swipeDown":"JUMP"},"pages":{"pages":[]}}""",
            """{"app":"KoLauncher","version":1,"appearance":{},"gestures":{},"pages":{"pages":[]}}""",
            """{"app":"KoLauncher","version":"one","appearance":{},"gestures":{},"pages":{"pages":[]}}""",
        )

        for (text in damaged) {
            assertEquals(text, BackupImportResult.Damaged, backup.import(text))
        }

        assertEquals(before, Triple(appearance.state.value, gestures.state.value, pages.state.value))
        assertTrue(released.isEmpty())
    }

    @Test
    fun `a Backup from a newer version fails saying so and changes nothing`() = runTest {
        setUpSettings()
        val before = Triple(appearance.state.value, gestures.state.value, pages.state.value)

        val result = backup.import("""{"app":"KoLauncher","version":99,"somethingNew":true}""")

        assertEquals(BackupImportResult.TooNew(99), result)
        assertEquals(before, Triple(appearance.state.value, gestures.state.value, pages.state.value))
    }

    @Test
    fun `an old Backup's Date and Screen Time items import as Clocks`() = runTest {
        val old = """
            {"app":"KoLauncher","version":1,
             "appearance":{"theme":"LIGHT","backgroundOpacity":100,"boldText":false,"textScale":1.0,"labelAlignment":"START","reduceAnimations":false},
             "gestures":{"swipeDown":"NOTIFICATIONS","doubleTapToLock":false},
             "pages":{"pages":[{"id":"home","name":"Home","items":[
               {"id":"d","col":1,"row":2,"spanX":4,"spanY":3,"zIndex":5,"widget":{"type":"date_screen_time","alignment":"CENTER","showScreenTime":true,
                 "calendarApp":{"packageName":"org.example.calendar","activityName":"org.example.calendar.Main","userSerial":0}}}
             ]}]}}
        """.trimIndent()

        val result = backup.import(old)

        assertTrue(result is BackupImportResult.Restored)
        assertEquals(
            PageItem("d", 1, 2, 4, 3, 5, LauncherWidget.Clock(HorizontalAlignment.CENTER, calendar, showDate = true)),
            pages.state.value.pages.single().items.single(),
        )
    }

    @Test
    fun `an old Backup's single background opacity applies to both Home and the App drawer`() = runTest {
        val old = """
            {"app":"KoLauncher","version":1,
             "appearance":{"theme":"LIGHT","backgroundOpacity":30},
             "gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]}}
        """.trimIndent()

        val result = backup.import(old)

        assertTrue(result is BackupImportResult.Restored)
        assertEquals(30, appearance.state.value.homeBackgroundOpacity)
        assertEquals(30, appearance.state.value.drawerBackgroundOpacity)
    }

    @Test
    fun `a Backup with both opacities imports each, ignoring the old single one`() = runTest {
        val text = """
            {"app":"KoLauncher","version":1,
             "appearance":{"backgroundOpacity":30,"homeBackgroundOpacity":10,"drawerBackgroundOpacity":80},
             "gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]}}
        """.trimIndent()

        backup.import(text)

        assertEquals(10, appearance.state.value.homeBackgroundOpacity)
        assertEquals(80, appearance.state.value.drawerBackgroundOpacity)
    }

    @Test
    fun `a Hosted widget written into a file by hand is not imported`() = runTest {
        val text = """
            {"app":"KoLauncher","version":1,"appearance":{},"gestures":{},
             "pages":{"pages":[{"id":"home","name":"Home","items":[
               {"id":"h","col":0,"row":0,"spanX":2,"spanY":2,"widget":{"type":"hosted","appWidgetId":5,"provider":{"packageName":"a","className":"b","userSerial":0}}}
             ]}]}}
        """.trimIndent()

        backup.import(text)

        assertTrue(pages.state.value.pages.single().items.isEmpty())
    }

    @Test
    fun `a font already stored on this device keeps its name`() = runTest {
        setUpSettings()
        val exported = backup.export()
        fonts.file = File("font.ttf")

        backup.import(exported)

        assertEquals("Literata.ttf", appearance.state.value.customFontName)
    }

    private fun withAppearance(json: String) =
        """{"app":"KoLauncher","version":1,"appearance":$json,"gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]}}"""

    @Test
    fun `an old Backup without volume keys reads them as off`() = runTest {
        gestures.state.value = GestureBindings(volumeKeys = true, volumeKeysReversed = true)

        val result = backup.import(withAppearance("""{"theme":"LIGHT"}"""))

        assertTrue(result is BackupImportResult.Restored)
        assertEquals(GestureBindings(), gestures.state.value)
    }

    @Test
    fun `an old Backup without an Accent reads as Off`() = runTest {
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x123456)

        val result = backup.import(withAppearance("""{"theme":"LIGHT"}"""))

        assertTrue(result is BackupImportResult.Restored)
        assertEquals(AccentMode.OFF, appearance.state.value.accentMode)
        assertEquals(null, appearance.state.value.accentColor)
    }

    @Test
    fun `a Backup stores the custom colour as hex and the Backup version stays 1`() = runTest {
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x1A73E8)

        val exported = backup.export()

        assertTrue(exported.contains("\"version\": 1"))
        assertTrue(exported.contains("\"accentMode\": \"CUSTOM\""))
        assertTrue(exported.contains("\"accentColor\": \"#1A73E8\""))
    }

    @Test
    fun `System keeps the stored Custom colour in a Backup, so switching back to Custom restores it`() = runTest {
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.SYSTEM, accentColor = 0xABCDEF)

        val exported = backup.export()
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x111111)
        backup.import(exported)

        assertTrue(exported.contains("\"accentMode\": \"SYSTEM\""))
        assertTrue(exported.contains("\"accentColor\": \"#ABCDEF\""))
        assertEquals(AccentMode.SYSTEM, appearance.state.value.accentMode)
        assertEquals(0xABCDEF, appearance.state.value.accentColor)
    }

    @Test
    fun `a Backup with an unknown Accent mode or an invalid colour is damaged and changes nothing`() = runTest {
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x123456)
        val before = appearance.state.value

        listOf(
            """{"accentMode":"RAINBOW"}""",
            """{"accentMode":"CUSTOM","accentColor":"blue"}""",
            """{"accentMode":"CUSTOM"}""",
        ).forEach { json ->
            assertEquals(json, BackupImportResult.Damaged, backup.import(withAppearance(json)))
            assertEquals(before, appearance.state.value)
        }
    }

    @Test
    fun `a failed import puts the Accent back as it was`() = runTest {
        setUpSettings()
        val exported = backup.export()
        val before = AppearanceSettings(accentMode = AccentMode.SYSTEM)
        appearance.state.value = before
        gestures.failSwipeDown = true

        assertEquals(BackupImportResult.WriteFailed, backup.import(exported))
        assertEquals(before, appearance.state.value)
    }

    @Test
    fun `a write that fails midway puts everything back and frees no widgets`() = runTest {
        setUpSettings()
        val exported = backup.export()
        val appearanceBefore = AppearanceSettings(theme = ThemeMode.LIGHT, boldText = false)
        val gesturesBefore = GestureBindings(swipeDown = SwipeDownAction.NOTIFICATIONS)
        val pagesBefore = pages.state.value
        appearance.state.value = appearanceBefore
        gestures.state.value = gesturesBefore
        gestures.failSwipeDown = true

        val result = backup.import(exported)

        assertEquals(BackupImportResult.WriteFailed, result)
        assertEquals(appearanceBefore, appearance.state.value)
        assertEquals(gesturesBefore, gestures.state.value)
        assertEquals(pagesBefore, pages.state.value)
        assertTrue(released.isEmpty())
    }

    @Test
    fun `a stored font is reported as kept, not as one to choose again`() = runTest {
        setUpSettings()
        val exported = backup.export()
        fonts.file = File("font.ttf")

        assertEquals(BackupImportResult.Restored(fontToChooseAgain = null, fontKept = true), backup.import(exported))
    }

    private class FakeAppearance : AppearanceSettingsRepository {
        val state = MutableStateFlow(AppearanceSettings())
        override val appearance = state
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(theme = mode) }
        override suspend fun setHomeBackgroundOpacity(percent: Int) { state.value = state.value.copy(homeBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }
        override suspend fun setDrawerBackgroundOpacity(percent: Int) { state.value = state.value.copy(drawerBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }
        override suspend fun setCustomFontName(name: String?) { state.value = state.value.copy(customFontName = name) }
        override suspend fun setBackgroundImage(name: String?) { state.value = state.value.copy(backgroundImage = name) }
        override suspend fun setBoldText(enabled: Boolean) { state.value = state.value.copy(boldText = enabled) }
        override suspend fun setTextScale(scale: Float) { state.value = state.value.copy(textScale = AppearanceSettings.coerceTextScale(scale)) }
        override suspend fun setLabelAlignment(alignment: HorizontalAlignment) { state.value = state.value.copy(labelAlignment = alignment) }
        override suspend fun setReduceAnimations(enabled: Boolean) { state.value = state.value.copy(reduceAnimations = enabled) }
        override suspend fun setCardFill(dark: Boolean, color: Int?) {
            state.value = if (dark) state.value.copy(darkCardFill = color) else state.value.copy(lightCardFill = color)
        }
        override suspend fun setTextSize(role: TextRole, sp: Int) { state.value = state.value.copy(textSizes = state.value.textSizes.with(role, sp)) }
        override suspend fun setCornerRadius(dp: Int) { state.value = state.value.copy(cornerRadiusDp = dp) }
        override suspend fun setBorderWidth(dp: Int) { state.value = state.value.copy(borderWidthDp = dp) }
        override suspend fun setShadow(dp: Int) { state.value = state.value.copy(shadowDp = dp) }
        override suspend fun setShadowStyle(style: io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle) { state.value = state.value.copy(shadowStyle = style.coerced()) }
        override suspend fun setSavedPresets(presets: List<io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset>) { state.value = state.value.copy(savedPresets = presets) }
        override suspend fun setPaper(dark: Boolean, color: Int?) {
            state.value = if (dark) state.value.copy(darkPaper = color) else state.value.copy(lightPaper = color)
        }
        override suspend fun setInk(dark: Boolean, color: Int?) {
            state.value = if (dark) state.value.copy(darkInk = color) else state.value.copy(lightInk = color)
        }
        override suspend fun setSlideBetweenPages(enabled: Boolean) { state.value = state.value.copy(slideBetweenPages = enabled) }
        override suspend fun setReadingTextSize(size: io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize) { state.value = state.value.copy(readingTextSize = size) }
        override suspend fun setAccentMode(mode: AccentMode) { state.value = state.value.copy(accentMode = mode) }
        override suspend fun setAccentColor(color: Int?) { state.value = state.value.copy(accentColor = color) }
        override suspend fun setWidgetAccent(accent: io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent) {
            state.value = state.value.copy(widgetAccent = accent)
        }
    }

    private class FakeGestures : GestureBindingsRepository {
        val state = MutableStateFlow(GestureBindings())
        override val bindings = state
        override suspend fun setSwipeTarget(side: SwipeSide, target: GestureTarget?) {
            state.value = if (side == SwipeSide.LEFT) state.value.copy(swipeLeft = target) else state.value.copy(swipeRight = target)
        }
        var failSwipeDown = false
        override suspend fun setSwipeDown(action: SwipeDownAction) {
            if (failSwipeDown) throw java.io.IOException("disk full")
            state.value = state.value.copy(swipeDown = action)
        }
        override suspend fun setDoubleTapToLock(enabled: Boolean) { state.value = state.value.copy(doubleTapToLock = enabled) }
        override suspend fun setVolumeKeys(enabled: Boolean) { state.value = state.value.copy(volumeKeys = enabled) }
        override suspend fun setVolumeKeysReversed(enabled: Boolean) { state.value = state.value.copy(volumeKeysReversed = enabled) }
    }

    private class FakePages : PageLayoutRepository {
        val state = MutableStateFlow(PageLayout.firstLaunch())
        override val layout = state
        override suspend fun update(transform: (PageLayout) -> PageLayout) { state.value = transform(state.value) }
    }

    private class FakeFonts : CustomFontStore {
        var file: File? = null
        override suspend fun import(uri: String): String? = null
        override suspend fun clear() { file = null }
        override suspend fun storedFontFile(): File? = file
    }
}
