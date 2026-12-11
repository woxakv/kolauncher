package io.github.woxakv.koreaderlauncher.data.apps

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class DataStoreAppOverridesRepositoryTest {

    private val file = File.createTempFile("app_overrides_test", ".pb").apply {
        delete()
        deleteOnExit()
    }

    private fun TestScope.newRepository() =
        DataStoreAppOverridesRepository(appOverridesDataStore(backgroundScope) { file })

    private val maps = AppId("pkg.maps", "pkg.maps.Main", userSerial = 0)
    private val workMaps = maps.copy(userSerial = 10)

    @Test
    fun `a fresh store has no overrides`() = runTest {
        assertEquals(AppOverrides(), newRepository().overrides.first())
    }

    @Test
    fun `hidden apps and labels are stored per app and profile`() = runTest {
        val repository = newRepository()

        repository.setHidden(maps, hidden = true)
        repository.setLabel(workMaps, "Work maps")

        assertEquals(
            AppOverrides(hidden = setOf(maps), labels = mapOf(workMaps to "Work maps")),
            repository.overrides.first(),
        )
    }

    @Test
    fun `unhiding and clearing a label remove the override`() = runTest {
        val repository = newRepository()
        repository.setHidden(maps, hidden = true)
        repository.setLabel(maps, "Directions")

        repository.setHidden(maps, hidden = false)
        assertEquals(AppOverrides(labels = mapOf(maps to "Directions")), repository.overrides.first())

        repository.setLabel(maps, null)
        assertEquals(AppOverrides(), repository.overrides.first())
    }
}
