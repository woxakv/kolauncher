package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class BackgroundImageUseCasesTest {

    private val appearance = MutableStateFlow(AppearanceSettings())

    /** Only what the two use cases touch; anything else fails the test. */
    private val settings = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(AppearanceSettingsRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "getAppearance" -> appearance
            "setBackgroundImage" -> Unit.also { appearance.value = appearance.value.copy(backgroundImage = args[0] as String?) }
            "setHomeBackgroundOpacity" -> Unit.also { appearance.value = appearance.value.copy(homeBackgroundOpacity = args[0] as Int) }
            "setDrawerBackgroundOpacity" -> Unit.also { appearance.value = appearance.value.copy(drawerBackgroundOpacity = args[0] as Int) }
            else -> error("unexpected ${method.name}")
        }
    } as AppearanceSettingsRepository

    private var imported: String? = "background_1"
    private val images = object : BackgroundImageStore {
        override suspend fun import(uri: String) = imported
        override suspend fun clear() {}
        override suspend fun file(name: String): File? = null
    }

    @Test
    fun `a picture added to a solid background is made visible`() = runTest {
        ImportBackgroundImageUseCase(settings, images)("content://picture")

        assertEquals("background_1", appearance.value.backgroundImage)
        assertEquals(0, appearance.value.homeBackgroundOpacity)
        assertEquals(0, appearance.value.drawerBackgroundOpacity)
    }

    @Test
    fun `a chosen partial opacity is kept`() = runTest {
        appearance.value = AppearanceSettings(homeBackgroundOpacity = 40, drawerBackgroundOpacity = 60)

        ImportBackgroundImageUseCase(settings, images)("content://picture")

        assertEquals(40, appearance.value.homeBackgroundOpacity)
        assertEquals(60, appearance.value.drawerBackgroundOpacity)
    }

    @Test
    fun `an unreadable file changes nothing`() = runTest {
        imported = null

        assertFalse(ImportBackgroundImageUseCase(settings, images)("content://notes.txt"))
        assertEquals(AppearanceSettings(), appearance.value)
    }

    @Test
    fun `removing the picture goes back to a solid background`() = runTest {
        appearance.value = AppearanceSettings(backgroundImage = "background_1", homeBackgroundOpacity = 0, drawerBackgroundOpacity = 0)

        RemoveBackgroundImageUseCase(settings, images)()

        assertNull(appearance.value.backgroundImage)
        assertEquals(100, appearance.value.homeBackgroundOpacity)
        assertEquals(100, appearance.value.drawerBackgroundOpacity)
    }
}
