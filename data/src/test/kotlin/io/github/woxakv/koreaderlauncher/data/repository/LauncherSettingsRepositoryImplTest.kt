package io.github.woxakv.koreaderlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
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

class LauncherSettingsRepositoryImplTest {

    private val repository = LauncherSettingsRepositoryImpl(
        File.createTempFile("launcher_settings_test", ".preferences_pb")
            .apply { deleteOnExit() }
            .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) },
    )

    @Test
    fun `grid cell size defaults, persists and stays within range`() = runTest {
        assertEquals(GridSettings.DEFAULT_CELL_SIZE_DP, repository.gridCellSizeDp.first())

        repository.setGridCellSizeDp(64)
        assertEquals(64, repository.gridCellSizeDp.first())

        repository.setGridCellSizeDp(1000)
        assertEquals(GridSettings.MAX_CELL_SIZE_DP, repository.gridCellSizeDp.first())
    }

    @Test
    fun `the status bar is hidden until the user shows it`() = runTest {
        assertFalse(repository.showStatusBar.first())

        repository.setShowStatusBar(true)
        assertTrue(repository.showStatusBar.first())
    }

    @Test
    fun `onboarding is not completed until it is marked so`() = runTest {
        assertFalse(repository.onboardingCompleted.first())

        repository.setOnboardingCompleted()
        assertTrue(repository.onboardingCompleted.first())
    }
}
