package io.github.woxakv.koreaderlauncher.domain.appearance

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class BackgroundImageUseCasesTest {

    private val appearance = MutableStateFlow(AppearanceSettings())

    /** Only what the use cases touch; anything else fails the test. */
    private val settings = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(AppearanceSettingsRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "getAppearance" -> appearance
            "setBackgroundImage" -> Unit.also { appearance.value = appearance.value.copy(backgroundImage = args[0] as String?) }
            "setBackgroundImages" -> Unit.also {
                @Suppress("UNCHECKED_CAST")
                appearance.value = appearance.value.copy(backgroundImages = args[0] as List<String>)
            }
            "setHomeBackgroundOpacity" -> Unit.also { appearance.value = appearance.value.copy(homeBackgroundOpacity = args[0] as Int) }
            "setDrawerBackgroundOpacity" -> Unit.also { appearance.value = appearance.value.copy(drawerBackgroundOpacity = args[0] as Int) }
            else -> error("unexpected ${method.name}")
        }
    } as AppearanceSettingsRepository

    private var imported: String? = "background_1"
    private val deleted = mutableListOf<String>()
    private var cleared = false
    private val images = object : BackgroundImageStore {
        override suspend fun import(uri: String) = imported
        override suspend fun delete(name: String) { deleted += name }
        override suspend fun clear() { cleared = true }
        override suspend fun file(name: String): File? = null
    }

    private fun withPictures(vararg names: String, current: String? = names.firstOrNull()) {
        appearance.value = AppearanceSettings(
            backgroundImage = current,
            backgroundImages = names.toList(),
            homeBackgroundOpacity = 0,
            drawerBackgroundOpacity = 0,
        )
    }

    @Test
    fun `a picture added to a solid background becomes the current one and is made visible`() = runTest {
        ImportBackgroundImageUseCase(settings, images)("content://picture")

        assertEquals("background_1", appearance.value.backgroundImage)
        assertEquals(listOf("background_1"), appearance.value.backgroundImages)
        assertEquals(0, appearance.value.homeBackgroundOpacity)
        assertEquals(0, appearance.value.drawerBackgroundOpacity)
    }

    @Test
    fun `a later picture joins the list and leaves the current one showing`() = runTest {
        withPictures("background_0")

        ImportBackgroundImageUseCase(settings, images)("content://picture")

        assertEquals(listOf("background_0", "background_1"), appearance.value.backgroundImages)
        assertEquals("background_0", appearance.value.backgroundImage)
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
    fun `tapping a picture makes it current, and a name not in the list changes nothing`() = runTest {
        withPictures("a", "b", "c")

        SelectBackgroundImageUseCase(settings)("c")
        assertEquals("c", appearance.value.backgroundImage)

        SelectBackgroundImageUseCase(settings)("gone")
        assertEquals("c", appearance.value.backgroundImage)
    }

    @Test
    fun `removing a picture that is not current keeps the current one`() = runTest {
        withPictures("a", "b", "c", current = "c")

        RemoveBackgroundImageUseCase(settings, images)("a")

        assertEquals(listOf("b", "c"), appearance.value.backgroundImages)
        assertEquals("c", appearance.value.backgroundImage)
        assertEquals(listOf("a"), deleted)
    }

    @Test
    fun `removing the current picture moves to the next in order, and the first after the last`() = runTest {
        withPictures("a", "b", "c", current = "b")
        RemoveBackgroundImageUseCase(settings, images)("b")
        assertEquals("c", appearance.value.backgroundImage)

        RemoveBackgroundImageUseCase(settings, images)("c")
        assertEquals("a", appearance.value.backgroundImage)
    }

    @Test
    fun `removing the only picture goes back to a solid background`() = runTest {
        withPictures("a")

        RemoveBackgroundImageUseCase(settings, images)("a")

        assertNull(appearance.value.backgroundImage)
        assertTrue(appearance.value.backgroundImages.isEmpty())
        assertEquals(100, appearance.value.homeBackgroundOpacity)
        assertEquals(100, appearance.value.drawerBackgroundOpacity)
    }

    @Test
    fun `removing every picture goes back to a solid background`() = runTest {
        withPictures("a", "b")

        RemoveAllBackgroundImagesUseCase(settings, images)()

        assertNull(appearance.value.backgroundImage)
        assertTrue(appearance.value.backgroundImages.isEmpty())
        assertEquals(100, appearance.value.homeBackgroundOpacity)
        assertTrue(cleared)
    }
}
