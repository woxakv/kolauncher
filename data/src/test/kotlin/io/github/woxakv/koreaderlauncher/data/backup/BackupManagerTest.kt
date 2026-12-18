package io.github.woxakv.koreaderlauncher.data.backup

import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.backup.BackupWidget
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.backup.AppOverridesRestore
import io.github.woxakv.koreaderlauncher.domain.backup.DisabledDictionaries
import io.github.woxakv.koreaderlauncher.domain.backup.VocabReviewBackup
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardState
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardDirection
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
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
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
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
    private val launcher = FakeLauncher()
    private val apps = FakeApps()
    private val profiles = FakeProfiles()
    private val filter = FakeFilter()
    private val dictionaries = FakeDictionaries()
    private val reviews = FakeReviews()
    private val host = FakeHost()
    private val widgetSettings = FakeWidgetSettings()
    private val language = FakeLanguage()
    private val backup = BackupManagerImpl(
        appearance, gestures, pages, fonts, { released += it },
        launcher, apps, apps, profiles, filter, dictionaries, reviews, host, widgetSettings, language,
    )

    /** [exported] as an app from before widgets and the rest were in a Backup wrote it. */
    private fun asVersion1(exported: String): String {
        val root = Json.parseToJsonElement(exported) as JsonObject
        val new = setOf("widgets", "launcher", "apps", "vocabulary", "language")
        return JsonObject(root.filterKeys { it !in new } + ("version" to JsonPrimitive(1))).toString()
    }

    private val hostedWidget = HostedWidget(77, WidgetProvider("org.example.w", "org.example.w.Provider", 0L))

    private val calendar = AppId("org.example.calendar", "org.example.calendar.Main", 0L)

    private fun setUpSettings() {
        appearance.state.value = AppearanceSettings(
            theme = ThemeMode.DARK,
            homeBackgroundOpacity = 40,
            drawerBackgroundOpacity = 70,
            fonts = FontSettings(
                fonts = listOf(CustomFont("a", "Literata"), CustomFont("b", "Script")),
                default = FontRef.Added("a"),
                roles = mapOf(TextRole.QUOTE to FontRef.Added("b"), TextRole.CAPTION to FontRef.System),
            ),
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
            textSizes = TextSizes(screenTitle = 32, caption = 15, quote = 24),
            cornerRadiusDp = 16,
            borderWidthDp = 2,
            shadowDp = 3,
            shadowStyle = io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle(4, 5, 0, 0x222222),
            backgroundImage = "picture.png",
            backgroundRotation = io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation(
                true, 2.5, io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder.RANDOM, 999L, listOf("x"),
            ),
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

        assertTrue(result is BackupImportResult.Restored)
        assertEquals(listOf("Literata", "Script"), (result as BackupImportResult.Restored).missingFonts)
        assertTrue(result.chooseBackground)
        val restored = appearance.state.value
        // The fonts come back as names without files, with new ids.
        assertEquals(listOf("Literata", "Script"), restored.fonts.fonts.map { it.name })
        val (literata, script) = restored.fonts.fonts.map { FontRef.Added(it.id) }
        assertEquals(literata, restored.fonts.default)
        assertEquals(mapOf(TextRole.QUOTE to script, TextRole.CAPTION to FontRef.System), restored.fonts.roles)
        // The picture files are not in a Backup, so what was shown and when is left to this device; the Rotation settings come back.
        val rotation = before.first.backgroundRotation.copy(lastChangeAt = 0, shown = emptyList())
        assertEquals(before.first.copy(backgroundImage = null, backgroundRotation = rotation, fonts = restored.fonts), restored)
        assertEquals(before.second, gestures.state.value)
        assertEquals(withoutHosted(before.third), pages.state.value)
    }

    private suspend fun setUpAndExport() = backup.export()

    @Test
    fun `a Backup lists the Hosted widgets and importing hands them back to be placed`() = runTest {
        setUpSettings()
        widgetSettings.values[77] = mapOf("rows" to 2, "heading" to "Up next", "cover" to false)
        val exported = backup.export()

        val result = backup.import(exported) as BackupImportResult.Restored

        assertEquals(
            listOf(
                BackupWidget(
                    "Example: Widget", "home", PageItem("h", 0, 9, 4, 4, 0, HostedWidget(0, hostedWidget.provider)),
                    mapOf("rows" to 2, "heading" to "Up next", "cover" to false),
                ),
            ),
            result.widgets,
        )
        // This device's widgets are gone, to make way.
        assertTrue(pages.state.value.pages.none { page -> page.items.any { it.widget is HostedWidget } })
        assertEquals(listOf(77), released)
        assertTrue(backup.replacesWidgets(exported))
        assertFalse(backup.replacesWidgets(asVersion1(exported)))
    }

    @Test
    fun `a widget's font travels by name, and a work widget finds this device's work profile`() = runTest {
        appearance.state.value = AppearanceSettings(fonts = FontSettings(listOf(CustomFont("a", "Literata"))))
        profiles.list.value = listOf(UserProfile(0, ProfileType.PERSONAL, false), UserProfile(10, ProfileType.WORK, false))
        val work = HostedWidget(5, WidgetProvider("org.example.w", "org.example.w.Provider", 10L))
        pages.state.value = PageLayout(listOf(Page("home", "Home", listOf(PageItem("h", 0, 0, 2, 2, 0, work)))))
        widgetSettings.values[5] = mapOf("look_font_caption" to "a", "look_font_quote" to "")
        val exported = backup.export()
        appearance.state.value = AppearanceSettings()
        profiles.list.value = listOf(UserProfile(0, ProfileType.PERSONAL, false), UserProfile(14, ProfileType.WORK, false))

        val widget = (backup.import(exported) as BackupImportResult.Restored).widgets.single()

        val id = appearance.state.value.fonts.fonts.single().id
        assertEquals(mapOf("look_font_caption" to id, "look_font_quote" to ""), widget.settings)
        assertEquals(14L, (widget.item.widget as HostedWidget).provider.userSerial)
    }

    @Test
    fun `the drawer, grid, navigation bar and status bar settings are restored`() = runTest {
        launcher.autoOpenKeyboard.value = false
        launcher.drawerArrangement.value = Arrangement(kind = ArrangementKind.GRID, icons = IconPosition.RIGHT, gridLabels = false, columns = 5, size = IconSize.SMALL)
        launcher.iconPack.value = "com.donnnno.arcticons"
        launcher.grayscaleIcons.value = true
        launcher.librarySort.value = LibrarySort.TITLE
        launcher.libraryGroupBy.value = GroupBy.AUTHOR
        launcher.openSingleSearchMatch.value = true
        launcher.drawerVerticalAlignment.value = VerticalAlignment.BOTTOM
        launcher.gridCellSizeDp.value = 64
        launcher.pageSpacing.value = PageSpacing(externalHorizontalDp = 24, externalVerticalDp = 12, gapDp = 8)
        launcher.showStatusBar.value = true
        val nav = NavBarSettings(showOnHome = true, names = mapOf(NavTab.STATS to "Numbers"), hidden = setOf(NavTab.VOCABULARY))
        launcher.navBar.value = nav
        val exported = backup.export()
        val after = FakeLauncher()
        launcher.copyFrom(after)

        backup.import(exported)

        assertEquals(false, launcher.autoOpenKeyboard.value)
        assertEquals(
            Arrangement(kind = ArrangementKind.GRID, icons = IconPosition.RIGHT, gridLabels = false, columns = 5, size = IconSize.SMALL),
            launcher.drawerArrangement.value,
        )
        assertEquals("com.donnnno.arcticons", launcher.iconPack.value)
        assertEquals(true, launcher.grayscaleIcons.value)
        assertEquals(LibrarySort.TITLE, launcher.librarySort.value)
        assertEquals(GroupBy.AUTHOR, launcher.libraryGroupBy.value)
        assertEquals(true, launcher.openSingleSearchMatch.value)
        assertEquals(VerticalAlignment.BOTTOM, launcher.drawerVerticalAlignment.value)
        assertEquals(64, launcher.gridCellSizeDp.value)
        assertEquals(PageSpacing(24, 12, 8), launcher.pageSpacing.value)
        assertEquals(true, launcher.showStatusBar.value)
        assertEquals(nav, launcher.navBar.value)
    }

    @Test
    fun `the App language is restored, and a Backup from before it leaves this one`() = runTest {
        language.state.value = AppLanguage.FRENCH
        val exported = backup.export()
        language.state.value = AppLanguage.ENGLISH

        backup.import(asVersion1(exported))
        assertEquals(AppLanguage.ENGLISH, language.state.value)

        backup.import(exported)
        assertEquals(AppLanguage.FRENCH, language.state.value)
    }

    @Test
    fun `hidden and renamed apps replace this device's`() = runTest {
        val mail = AppId("org.mail", "org.mail.Main", 0L)
        apps.state.value = AppOverrides(hidden = setOf(calendar), labels = mapOf(mail to "Post"))
        val exported = backup.export()
        apps.state.value = AppOverrides(hidden = setOf(mail))

        backup.import(exported)

        assertEquals(AppOverrides(hidden = setOf(calendar), labels = mapOf(mail to "Post")), apps.state.value)
    }

    @Test
    fun `the vocabulary filter and dictionary choices are replaced and reviews merged`() = runTest {
        filter.selection = VocabFilterSelection(setOf(3L), setOf("en"))
        dictionaries.folders = setOf("webster")
        reviews.states = listOf(review("older-there", updated = 100), review("newer-there", updated = 100), review("only-there", updated = 100))
        val exported = backup.export()
        filter.selection = null
        dictionaries.folders = emptySet()
        reviews.states = listOf(review("older-there", updated = 200), review("newer-there", updated = 50), review("only-here", updated = 10))

        backup.import(exported)

        assertEquals(VocabFilterSelection(setOf(3L), setOf("en")), filter.selection)
        assertEquals(setOf("webster"), dictionaries.folders)
        assertEquals(
            mapOf("older-there" to 200L, "newer-there" to 100L, "only-there" to 100L, "only-here" to 10L),
            reviews.states.associate { it.word to it.updatedAtEpochSeconds },
        )
    }

    @Test
    fun `a failed import keeps this device's widgets and reviews`() = runTest {
        setUpSettings()
        reviews.states = listOf(review("word", updated = 100))
        val exported = backup.export()
        reviews.states = listOf(review("word", updated = 1))
        launcher.failWrites = true
        val before = pages.state.value

        assertEquals(BackupImportResult.WriteFailed, backup.import(exported))

        assertEquals(before, pages.state.value)
        assertTrue(released.isEmpty())
        assertEquals(1L, reviews.states.single().updatedAtEpochSeconds)
    }

    private fun review(word: String, updated: Long) =
        VocabCardState(word, VocabCardDirection.WORD_TO_DEFINITION, 2.5, 1.0, 0, 1, 0, false, updated)

    @Test
    fun `the Backup file leaves out the background picture`() = runTest {
        setUpSettings()

        assertFalse(backup.export().contains("picture.png"))
    }

    @Test
    fun `importing leaves the Hosted widgets on this device's Pages as they are`() = runTest {
        setUpSettings()
        val exported = asVersion1(backup.export())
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
        val exported = asVersion1(backup.export())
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
        val exported = asVersion1(backup.export())
        val extra = PageItem("x", 0, 0, 2, 2, 0, HostedWidget(88, WidgetProvider("org.example.x", "org.example.x.Provider", 0L)))
        pages.state.value = pages.state.value.copy(
            pages = pages.state.value.pages + Page("gone", "Gone", listOf(extra)),
        )

        backup.import(exported)

        assertFalse(pages.state.value.pages.any { it.id == "gone" })
        assertEquals(listOf(88), released)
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
    fun `a Backup without a Rotation leaves this device's Rotation alone`() = runTest {
        val mine = io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation(true, 6.0)
        appearance.state.value = appearance.state.value.copy(backgroundRotation = mine)
        val old = """
            {"app":"KoLauncher","version":1,
             "appearance":{"theme":"LIGHT"},
             "gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]}}
        """.trimIndent()

        backup.import(old)

        assertEquals(mine, appearance.state.value.backgroundRotation)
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
    fun `fonts on this device are matched by name and keep their files`() = runTest {
        setUpSettings()
        val exported = backup.export()
        appearance.state.value = AppearanceSettings(
            fonts = FontSettings(listOf(CustomFont("mine", "literata"), CustomFont("other", "Other"))),
        )
        fonts.files += "mine" to File("font.ttf")

        val result = backup.import(exported)

        assertEquals(listOf("Script"), (result as BackupImportResult.Restored).missingFonts)
        val restored = appearance.state.value.fonts
        assertEquals(FontRef.Added("mine"), restored.default)
        assertEquals(listOf("literata", "Other", "Script"), restored.fonts.map { it.name })
    }

    @Test
    fun `the fonts and sizes of Clock and App List follow their fonts to another device`() = runTest {
        appearance.state.value = AppearanceSettings(
            fonts = FontSettings(listOf(CustomFont("a", "Literata"), CustomFont("b", "Script"))),
        )
        val clock = LauncherWidget.Clock(
            timeFont = FontRef.Added("a"), dateFont = FontRef.System, timeScale = 70, dateScale = 80,
        )
        val appList = LauncherWidget.AppList(font = FontRef.Added("b"), textSize = 30)
        pages.state.value = PageLayout(
            listOf(Page("home", "Home", listOf(PageItem("c", 0, 0, 4, 2, 0, clock), PageItem("l", 0, 2, 4, 4, 0, appList)))),
        )
        val exported = backup.export()
        appearance.state.value = AppearanceSettings()
        pages.state.value = PageLayout.firstLaunch()

        backup.import(exported)

        val (literata, script) = appearance.state.value.fonts.fonts.map { FontRef.Added(it.id) }
        assertEquals(
            listOf(clock.copy(timeFont = literata), appList.copy(font = script)),
            pages.state.value.pages.single().items.map { it.widget },
        )
    }

    @Test
    fun `a widget pointing at a deleted font is exported without it`() = runTest {
        pages.state.value = PageLayout(
            listOf(Page("home", "Home", listOf(PageItem("l", 0, 0, 4, 4, 0, LauncherWidget.AppList(font = FontRef.Added("gone")))))),
        )
        val exported = backup.export()

        backup.import(exported)

        assertEquals(LauncherWidget.AppList(), pages.state.value.pages.single().items.single().widget)
    }

    @Test
    fun `the app drawer's font and size follow the font to another device`() = runTest {
        appearance.state.value = AppearanceSettings(
            fonts = FontSettings(listOf(CustomFont("a", "Literata"))),
            drawerText = DrawerText(FontRef.Added("a"), textSize = 30),
        )
        val exported = backup.export()
        appearance.state.value = AppearanceSettings()

        backup.import(exported)

        val restored = appearance.state.value
        assertEquals(DrawerText(FontRef.Added(restored.fonts.fonts.single().id), 30), restored.drawerText)
    }

    @Test
    fun `an old Backup naming one font restores it as the Default font`() = runTest {
        val result = backup.import(withAppearance("""{"customFontName":"Literata.ttf"}"""))

        assertEquals(BackupImportResult.Restored(missingFonts = listOf("Literata")), result)
        val restored = appearance.state.value.fonts
        assertEquals(listOf("Literata"), restored.fonts.map { it.name })
        assertEquals(FontRef.Added(restored.fonts.single().id), restored.default)
    }

    @Test
    fun `an old Backup naming no font leaves this device's fonts as they are`() = runTest {
        val mine = FontSettings(listOf(CustomFont("mine", "Mine")), default = FontRef.Added("mine"))
        appearance.state.value = AppearanceSettings(fonts = mine)

        backup.import(withAppearance("""{"theme":"LIGHT"}"""))

        assertEquals(mine, appearance.state.value.fonts)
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
    fun `a version 2 Backup restores the drawer as a List with its icon setting`() = runTest {
        val old = """{"app":"KoLauncher","version":2,"appearance":{},"gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]},
            "launcher":{"autoOpenKeyboard":true,"drawerIcons":"LEFT","openSingleSearchMatch":false,
            "drawerVerticalAlignment":"TOP","gridCellSizeDp":48,"pageMarginDp":8,"navShowOnHome":false,
            "navOrder":[],"navNames":{},"navHidden":[],"showStatusBar":false}}"""

        backup.import(old)

        assertEquals(Arrangement(icons = IconPosition.LEFT), launcher.drawerArrangement.value)
    }

    @Test
    fun `a Backup from before External spacing keeps its side margin and nothing above or below`() = runTest {
        val old = """{"app":"KoLauncher","version":2,"appearance":{},"gestures":{},"pages":{"pages":[{"id":"home","name":"Home","items":[]}]},
            "launcher":{"autoOpenKeyboard":true,"drawerIcons":"OFF","openSingleSearchMatch":false,
            "drawerVerticalAlignment":"TOP","gridCellSizeDp":48,"pageMarginDp":24,"navShowOnHome":false,
            "navOrder":[],"navNames":{},"navHidden":[],"showStatusBar":false}}"""

        backup.import(old)

        assertEquals(PageSpacing(externalHorizontalDp = 24, externalVerticalDp = 0, gapDp = 0), launcher.pageSpacing.value)
    }

    @Test
    fun `a Backup stores the custom colour as hex in version 3`() = runTest {
        appearance.state.value = AppearanceSettings(accentMode = AccentMode.CUSTOM, accentColor = 0x1A73E8)

        val exported = backup.export()

        assertTrue(exported.contains("\"version\": 3"))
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

    private class FakeAppearance : AppearanceSettingsRepository {
        val state = MutableStateFlow(AppearanceSettings())
        override val appearance = state
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(theme = mode) }
        override suspend fun setHomeBackgroundOpacity(percent: Int) { state.value = state.value.copy(homeBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }
        override suspend fun setDrawerBackgroundOpacity(percent: Int) { state.value = state.value.copy(drawerBackgroundOpacity = AppearanceSettings.coerceOpacity(percent)) }
        override suspend fun updateFonts(change: (FontSettings) -> FontSettings) { state.value = state.value.copy(fonts = change(state.value.fonts)) }
        override suspend fun setBackgroundImage(name: String?) { state.value = state.value.copy(backgroundImage = name) }
        override suspend fun setBackgroundImages(names: List<String>) { state.value = state.value.copy(backgroundImages = names) }
        override suspend fun setBackgroundRotation(rotation: io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation) { state.value = state.value.copy(backgroundRotation = rotation) }
        override suspend fun setBoldText(enabled: Boolean) { state.value = state.value.copy(boldText = enabled) }
        override suspend fun setTextScale(scale: Float) { state.value = state.value.copy(textScale = AppearanceSettings.coerceTextScale(scale)) }
        override suspend fun setDrawerText(text: DrawerText) { state.value = state.value.copy(drawerText = text) }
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
        val files = mutableMapOf<String, File>()
        override suspend fun import(uri: String, id: String): String? = null
        override suspend fun delete(id: String) { files -= id }
        override suspend fun file(id: String): File? = files[id]
    }

    private class FakeLauncher : LauncherSettingsRepository {
        var failWrites = false
        override val autoOpenKeyboard = MutableStateFlow(true)
        override val drawerArrangement = MutableStateFlow(Arrangement())
        override val iconPack = MutableStateFlow<String?>(null)
        override suspend fun setIconPack(packageName: String?) { iconPack.value = packageName }
        override val grayscaleIcons = MutableStateFlow(false)
        override suspend fun setGrayscaleIcons(enabled: Boolean) { grayscaleIcons.value = enabled }
        override val librarySort = MutableStateFlow(LibrarySort.LATEST_OPENED)
        override suspend fun setLibrarySort(sort: LibrarySort) { librarySort.value = sort }
        override val libraryGroupBy = MutableStateFlow(GroupBy.NONE)
        override suspend fun setLibraryGroupBy(groupBy: GroupBy) { libraryGroupBy.value = groupBy }
        override val openSingleSearchMatch = MutableStateFlow(false)
        override val drawerVerticalAlignment = MutableStateFlow(VerticalAlignment.TOP)
        override val gridCellSizeDp = MutableStateFlow(48)
        override val pageSpacing = MutableStateFlow(PageSpacing(8, 8, 0))
        override val navBar = MutableStateFlow(NavBarSettings())
        override val learnedHomeGestures = MutableStateFlow(emptySet<HomeGesture>())
        override val showStatusBar = MutableStateFlow(false)
        override val onboardingCompleted = MutableStateFlow(true)
        override suspend fun setAutoOpenKeyboard(enabled: Boolean) { if (failWrites) error("disk"); autoOpenKeyboard.value = enabled }
        override suspend fun setDrawerArrangement(arrangement: Arrangement) { drawerArrangement.value = arrangement }
        override suspend fun setOpenSingleSearchMatch(enabled: Boolean) { openSingleSearchMatch.value = enabled }
        override suspend fun setDrawerVerticalAlignment(alignment: VerticalAlignment) { drawerVerticalAlignment.value = alignment }
        override suspend fun setGridCellSizeDp(cellSizeDp: Int) { gridCellSizeDp.value = cellSizeDp }
        override suspend fun setPageSpacing(spacing: PageSpacing) { pageSpacing.value = spacing }
        override suspend fun setNavBar(settings: NavBarSettings) { navBar.value = settings }
        override suspend fun setHomeGestureLearned(gesture: HomeGesture) = Unit
        override suspend fun setShowStatusBar(show: Boolean) { showStatusBar.value = show }
        override suspend fun setOnboardingCompleted() = Unit

        fun copyFrom(other: FakeLauncher) {
            autoOpenKeyboard.value = other.autoOpenKeyboard.value
            drawerArrangement.value = other.drawerArrangement.value
            iconPack.value = other.iconPack.value
            grayscaleIcons.value = other.grayscaleIcons.value
            librarySort.value = other.librarySort.value
            libraryGroupBy.value = other.libraryGroupBy.value
            openSingleSearchMatch.value = other.openSingleSearchMatch.value
            drawerVerticalAlignment.value = other.drawerVerticalAlignment.value
            gridCellSizeDp.value = other.gridCellSizeDp.value
            pageSpacing.value = other.pageSpacing.value
            navBar.value = other.navBar.value
            showStatusBar.value = other.showStatusBar.value
        }
    }

    private class FakeApps : AppOverridesRepository, AppOverridesRestore {
        val state = MutableStateFlow(AppOverrides())
        override val overrides = state
        override suspend fun setHidden(app: AppId, hidden: Boolean) = Unit
        override suspend fun setLabel(app: AppId, label: String?) = Unit
        override suspend fun replaceAll(overrides: AppOverrides) { state.value = overrides }
    }

    private class FakeProfiles : UserProfilesRepository {
        val list = MutableStateFlow(listOf(UserProfile(0, ProfileType.PERSONAL, false)))
        override fun profiles() = list
        override fun setPaused(profile: UserProfile, paused: Boolean) = Unit
    }

    private class FakeFilter : VocabFilterRepository {
        var selection: VocabFilterSelection? = null
        override suspend fun getSelection() = selection
        override suspend fun setSelection(selection: VocabFilterSelection) { this.selection = selection }
    }

    private class FakeDictionaries : DisabledDictionaries {
        var folders = emptySet<String>()
        override suspend fun disabled() = folders
        override suspend fun setDisabled(folders: Set<String>) { this.folders = folders }
    }

    private class FakeReviews : VocabReviewBackup {
        var states = emptyList<VocabCardState>()
        override suspend fun allStates() = states
        override suspend fun save(states: List<VocabCardState>) {
            val words = states.map { it.word to it.direction }.toSet()
            this.states = this.states.filterNot { (it.word to it.direction) in words } + states
        }
    }

    private class FakeHost : WidgetHost by WidgetHost.None {
        override fun installedProviders() = listOf(
            WidgetProviderInfo(WidgetProvider("org.example.w", "org.example.w.Provider", 0L), "Widget", "Example", 40, 40),
        )
    }

    private class FakeWidgetSettings : WidgetSettingsStore {
        val values = mutableMapOf<Int, Map<String, Any>>()
        override suspend fun read(widget: HostedWidget) = values[widget.appWidgetId].orEmpty()
        override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) = Unit
    }
}

private class FakeLanguage : AppLanguageRepository {
    val state = MutableStateFlow(AppLanguage.SYSTEM)
    override val language = state
    override suspend fun set(language: AppLanguage) {
        state.value = language
    }
}
