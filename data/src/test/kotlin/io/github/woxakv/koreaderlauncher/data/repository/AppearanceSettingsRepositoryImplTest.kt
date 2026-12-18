package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFont
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppearanceSettingsRepositoryImplTest {

    private val dataStore = File.createTempFile("appearance_settings_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }
    private val repository = AppearanceSettingsRepositoryImpl(dataStore)

    @Test
    fun `the app drawer's font and size are stored, and cleared again`() = runTest {
        assertEquals(DrawerText(), repository.appearance.first().drawerText)

        repository.setDrawerText(DrawerText(FontRef.System, textSize = 30))
        assertEquals(DrawerText(FontRef.System, 30), repository.appearance.first().drawerText)

        repository.setDrawerText(DrawerText())
        assertEquals(DrawerText(), repository.appearance.first().drawerText)
    }

    @Test
    fun `the single opacity stored by an earlier version starts both new ones`() = runTest {
        dataStore.edit { it[intPreferencesKey("appearance_background_opacity")] = 40 }

        val appearance = repository.appearance.first()
        assertEquals(40, appearance.homeBackgroundOpacity)
        assertEquals(40, appearance.drawerBackgroundOpacity)

        repository.setHomeBackgroundOpacity(90)
        val after = repository.appearance.first()
        assertEquals(90, after.homeBackgroundOpacity)
        assertEquals(40, after.drawerBackgroundOpacity)
    }

    @Test
    fun `the single picture stored by an earlier version becomes the first and current one`() = runTest {
        dataStore.edit { it[stringPreferencesKey("appearance_background_image")] = "background_7" }

        val appearance = repository.appearance.first()

        assertEquals("background_7", appearance.backgroundImage)
        assertEquals(listOf("background_7"), appearance.backgroundImages)
    }

    @Test
    fun `the Background pictures keep their order, and none is the default`() = runTest {
        assertEquals(emptyList<String>(), repository.appearance.first().backgroundImages)

        repository.setBackgroundImages(listOf("background_b", "background_a"))
        repository.setBackgroundImage("background_a")

        val appearance = repository.appearance.first()
        assertEquals(listOf("background_b", "background_a"), appearance.backgroundImages)
        assertEquals("background_a", appearance.backgroundImage)

        repository.setBackgroundImages(emptyList())
        assertEquals(emptyList<String>(), repository.appearance.first().backgroundImages)
    }

    @Test
    fun `the Rotation is off with a day's interval until set, then persists, and a bad stored interval reads as a day`() = runTest {
        assertEquals(BackgroundRotation(), repository.appearance.first().backgroundRotation)

        val rotation = BackgroundRotation(true, 0.5, RotationOrder.RANDOM, 1234L, listOf("a", "b"))
        repository.setBackgroundRotation(rotation)
        assertEquals(rotation, repository.appearance.first().backgroundRotation)

        dataStore.edit { it[androidx.datastore.preferences.core.doublePreferencesKey("appearance_rotation_hours")] = 0.0 }
        assertEquals(24.0, repository.appearance.first().backgroundRotation.intervalHours, 0.0)
    }

    @Test
    fun `the single font stored by an earlier version becomes the Default font`() = runTest {
        dataStore.edit { it[stringPreferencesKey("appearance_custom_font_name")] = "Literata.ttf" }
        val legacy = FontSettings(listOf(CustomFont("legacy", "Literata")), default = FontRef.Added("legacy"))

        assertEquals(legacy, repository.appearance.first().fonts)

        repository.updateFonts { it.removed("legacy") }
        assertEquals(FontSettings(), repository.appearance.first().fonts)
    }

    @Test
    fun `appearance defaults to light, solid, system font, regular weight and normal size`() = runTest {
        val appearance = repository.appearance.first()

        assertEquals(ThemeMode.LIGHT, appearance.theme)
        assertEquals(100, appearance.homeBackgroundOpacity)
        assertEquals(100, appearance.drawerBackgroundOpacity)
        assertEquals(FontSettings(), appearance.fonts)
        assertEquals(false, appearance.boldText)
        assertEquals(1f, appearance.textScale)
        assertEquals(HorizontalAlignment.START, appearance.labelAlignment)
        assertEquals(false, appearance.reduceAnimations)
        assertEquals(false, appearance.slideBetweenPages)
        assertEquals(ReadingTextSize.MEDIUM, appearance.readingTextSize)
        assertEquals(null, appearance.lightPaper)
        assertEquals(null, appearance.darkInk)
        assertEquals(null, appearance.lightCardFill)
        assertEquals(TextSizes(), appearance.textSizes)
        assertEquals(8, appearance.cornerRadiusDp)
        assertEquals(1, appearance.borderWidthDp)
    }

    @Test
    fun `each appearance setting persists on its own`() = runTest {
        repository.setThemeMode(ThemeMode.DARK)
        repository.setHomeBackgroundOpacity(40)
        repository.setDrawerBackgroundOpacity(70)
        val literata = FontSettings(
            fonts = listOf(CustomFont("a", "Literata", revision = 2), CustomFont("b", "Script")),
            default = FontRef.Added("a"),
            roles = mapOf(TextRole.QUOTE to FontRef.Added("b"), TextRole.CAPTION to FontRef.System),
        )
        repository.updateFonts { literata }
        repository.setBoldText(true)
        repository.setTextScale(1.3f)
        repository.setLabelAlignment(HorizontalAlignment.END)
        repository.setReduceAnimations(true)
        repository.setSlideBetweenPages(true)
        repository.setReadingTextSize(ReadingTextSize.LARGE)
        repository.setPaper(dark = false, 0xF4ECD8)
        repository.setInk(dark = true, 0xE8E8E8)
        repository.setCardFill(dark = false, 0xEFE8D2)
        repository.setTextSize(TextRole.BODY, 22)
        repository.setTextSize(TextRole.CAPTION, 3)
        repository.setCornerRadius(16)
        repository.setBorderWidth(99)

        assertEquals(
            AppearanceSettings(
                theme = ThemeMode.DARK,
                homeBackgroundOpacity = 40,
                drawerBackgroundOpacity = 70,
                fonts = literata,
                boldText = true,
                textScale = 1.3f,
                labelAlignment = HorizontalAlignment.END,
                reduceAnimations = true,
                slideBetweenPages = true,
                readingTextSize = ReadingTextSize.LARGE,
                lightPaper = 0xF4ECD8,
                darkInk = 0xE8E8E8,
                lightCardFill = 0xEFE8D2,
                textSizes = TextSizes(body = 22, caption = 14),
                cornerRadiusDp = 16,
                borderWidthDp = 4,
            ),
            repository.appearance.first(),
        )

        repository.updateFonts { FontSettings() }
        repository.setThemeMode(ThemeMode.FOLLOW_SYSTEM)
        val after = repository.appearance.first()
        assertEquals(FontSettings(), after.fonts)
        assertEquals(ThemeMode.FOLLOW_SYSTEM, after.theme)
        assertEquals(40, after.homeBackgroundOpacity)
        assertEquals(70, after.drawerBackgroundOpacity)
        assertEquals(true, after.boldText)
    }

    @Test
    fun `the shadow style is the soft default until set, then persists, stays in range and can be cleared`() = runTest {
        assertTrue(repository.appearance.first().shadowStyle.isDefault)

        repository.setShadowStyle(ShadowStyle(offsetXDp = 4, offsetYDp = 4, blurDp = 0, color = 0x222222))
        assertEquals(ShadowStyle(4, 4, 0, 0x222222), repository.appearance.first().shadowStyle)

        repository.setShadowStyle(ShadowStyle(offsetXDp = 99, blurDp = 99))
        assertEquals(ShadowStyle(ShadowStyle.MAX_OFFSET, 0, ShadowStyle.MAX_BLUR, null), repository.appearance.first().shadowStyle)

        repository.setShadowStyle(ShadowStyle())
        assertTrue(repository.appearance.first().shadowStyle.isDefault)
    }

    @Test
    fun `opacity and text scale stay within range`() = runTest {
        repository.setHomeBackgroundOpacity(150)
        repository.setDrawerBackgroundOpacity(150)
        repository.setTextScale(9f)
        assertEquals(100, repository.appearance.first().homeBackgroundOpacity)
        assertEquals(100, repository.appearance.first().drawerBackgroundOpacity)
        assertEquals(AppearanceSettings.MAX_TEXT_SCALE, repository.appearance.first().textScale)

        repository.setHomeBackgroundOpacity(-5)
        repository.setDrawerBackgroundOpacity(-5)
        repository.setTextScale(0.1f)
        assertEquals(0, repository.appearance.first().homeBackgroundOpacity)
        assertEquals(0, repository.appearance.first().drawerBackgroundOpacity)
        assertEquals(AppearanceSettings.MIN_TEXT_SCALE, repository.appearance.first().textScale)
    }

    @Test
    fun `the Accent is Off with no colour until set`() = runTest {
        val appearance = repository.appearance.first()

        assertEquals(AccentMode.OFF, appearance.accentMode)
        assertNull(appearance.accentColor)
    }

    @Test
    fun `the Accent mode and custom colour persist, and the colour can be cleared`() = runTest {
        repository.setAccentMode(AccentMode.CUSTOM)
        repository.setAccentColor(0x1A73E8)

        val set = repository.appearance.first()
        assertEquals(AccentMode.CUSTOM, set.accentMode)
        assertEquals(0x1A73E8, set.accentColor)

        repository.setAccentColor(null)
        assertNull(repository.appearance.first().accentColor)
    }

    @Test
    fun `an unknown stored Accent mode reads as Off`() = runTest {
        dataStore.edit { it[stringPreferencesKey("appearance_accent_mode")] = "RAINBOW" }

        assertEquals(AccentMode.OFF, repository.appearance.first().accentMode)
    }

    @Test
    fun `the widget accent is none until synced, then keeps both themes and can be cleared`() = runTest {
        assertEquals(WidgetAccent.NONE, repository.appearance.first().widgetAccent)

        repository.setWidgetAccent(WidgetAccent(0x0B57D0, 0xA8C7FA))
        assertEquals(WidgetAccent(0x0B57D0, 0xA8C7FA), repository.appearance.first().widgetAccent)

        repository.setWidgetAccent(WidgetAccent.NONE)
        assertEquals(WidgetAccent.NONE, repository.appearance.first().widgetAccent)
    }
}
