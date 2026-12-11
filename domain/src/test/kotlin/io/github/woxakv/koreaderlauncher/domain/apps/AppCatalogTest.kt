package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogTest {

    private fun app(label: String, userSerial: Long = 0) = InstalledApp(
        id = AppId(packageName = "pkg.${label.lowercase()}", activityName = "Main", userSerial = userSerial),
        label = label,
    )

    private val maps = app("Maps")
    private val clock = app("Clock")

    private val installed = FakeInstalledAppsRepository(listOf(maps, clock))
    private val overrides = FakeAppOverridesRepository()
    private val catalog = AppCatalog(installed, overrides)

    private suspend fun visibleLabels() = catalog.visibleApps().first().map { it.label }
    private suspend fun hiddenLabels() = catalog.hiddenApps().first().map { it.label }

    @Test
    fun `with no overrides every installed app is visible under its own label`() = runTest {
        assertEquals(listOf("Maps", "Clock"), visibleLabels())
        assertEquals(emptyList<String>(), hiddenLabels())
    }

    @Test
    fun `a hidden app moves from the visible apps to the hidden apps`() = runTest {
        catalog.hide(maps.id)

        assertEquals(listOf("Clock"), visibleLabels())
        assertEquals(listOf("Maps"), hiddenLabels())
    }

    @Test
    fun `unhiding an app makes it visible again`() = runTest {
        catalog.hide(maps.id)
        catalog.unhide(maps.id)

        assertEquals(listOf("Maps", "Clock"), visibleLabels())
        assertEquals(emptyList<String>(), hiddenLabels())
    }

    @Test
    fun `a renamed app shows its new label, hidden or not`() = runTest {
        catalog.rename(maps.id, "Directions")
        assertEquals(listOf("Directions", "Clock"), visibleLabels())

        catalog.hide(maps.id)
        assertEquals(listOf("Directions"), hiddenLabels())
    }

    @Test
    fun `renaming trims the label, and a blank label restores the app's own`() = runTest {
        catalog.rename(maps.id, "  Directions ")
        assertEquals(listOf("Directions", "Clock"), visibleLabels())

        catalog.rename(maps.id, "   ")
        assertEquals(listOf("Maps", "Clock"), visibleLabels())
    }

    @Test
    fun `overrides apply to one profile's copy of an app only`() = runTest {
        val workMaps = app("Maps", userSerial = 10)
        installed.apps.value = listOf(maps, workMaps)

        catalog.rename(workMaps.id, "Work maps")
        catalog.hide(maps.id)

        assertEquals(listOf("Work maps"), visibleLabels())
        assertEquals(listOf("Maps"), hiddenLabels())
    }

    @Test
    fun `overrides for apps that are no longer installed are ignored`() = runTest {
        catalog.hide(app("Gone").id)
        catalog.rename(app("Also gone").id, "Still gone")

        assertEquals(listOf("Maps", "Clock"), visibleLabels())
        assertEquals(emptyList<String>(), hiddenLabels())
    }
}
