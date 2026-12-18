package io.github.woxakv.koreaderlauncher.domain.apps

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class IconPackMappingTest {
    private val app = AppId("org.example.clock", "org.example.clock.Main", 0)

    @Test
    fun `an app is found by the component its icon pack lists`() {
        val mapping = IconPackMapping.of(
            listOf("ComponentInfo{org.example.clock/org.example.clock.Main}" to "clock"),
        )

        assertEquals("clock", mapping.drawableFor(app))
    }

    @Test
    fun `a class written with a leading dot is read against its package`() {
        val mapping = IconPackMapping.of(listOf("ComponentInfo{org.example.clock/.Main}" to "clock"))

        assertEquals("clock", mapping.drawableFor(app))
    }

    @Test
    fun `an app the pack does not list has no icon in it`() {
        val mapping = IconPackMapping.of(listOf("ComponentInfo{org.other/org.other.Main}" to "other"))

        assertNull(mapping.drawableFor(app))
    }

    @Test
    fun `the same app in another profile uses the same icon`() {
        val mapping = IconPackMapping.of(listOf("ComponentInfo{org.example.clock/org.example.clock.Main}" to "clock"))

        assertEquals("clock", mapping.drawableFor(app.copy(userSerial = 10)))
    }

    @Test
    fun `entries that are not components are passed over`() {
        val mapping = IconPackMapping.of(listOf("garbage" to "x", "ComponentInfo{/}" to "y", "" to "z"))

        assertNull(mapping.drawableFor(app))
    }
}
