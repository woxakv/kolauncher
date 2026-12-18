package io.github.woxakv.koreaderlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class LauncherSettingsRepositoryImplTest {
    private val dataStore = File.createTempFile("launcher_settings_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }
    private val repository = LauncherSettingsRepositoryImpl(dataStore)

    @Test
    fun `the Library tab starts on the latest opened, ungrouped`() = runTest {
        assertEquals(LibrarySort.LATEST_OPENED, repository.librarySort.first())
        assertEquals(GroupBy.NONE, repository.libraryGroupBy.first())
    }

    @Test
    fun `the Library's Sort and Group by are stored`() = runTest {
        repository.setLibrarySort(LibrarySort.TITLE)
        repository.setLibraryGroupBy(GroupBy.SERIES)

        assertEquals(LibrarySort.TITLE, repository.librarySort.first())
        assertEquals(GroupBy.SERIES, repository.libraryGroupBy.first())
    }

    @Test
    fun `an install that had Side margins keeps them, with nothing above or below and no Gap`() = runTest {
        dataStore.edit {
            it[booleanPreferencesKey("onboarding_completed")] = true
            it[intPreferencesKey("page_margin_dp")] = 24
        }

        assertEquals(PageSpacing(externalHorizontalDp = 24, externalVerticalDp = 0, gapDp = 0), repository.pageSpacing.first())
    }

    @Test
    fun `a new install gets External spacing on all four sides once onboarding completes`() = runTest {
        repository.setOnboardingCompleted()

        assertEquals(PageSpacing(16, 16, 0), repository.pageSpacing.first())
    }

    @Test
    fun `the global spacing is stored, kept within range`() = runTest {
        repository.setPageSpacing(PageSpacing(externalHorizontalDp = 20, externalVerticalDp = 12, gapDp = 100))

        assertEquals(PageSpacing(20, 12, 48), repository.pageSpacing.first())
    }

    @Test
    fun `a stored value this version doesn't know reads as the default`() = runTest {
        dataStore.edit {
            it[stringPreferencesKey("library_sort")] = "FROM_THE_FUTURE"
            it[stringPreferencesKey("library_group_by")] = "FROM_THE_FUTURE"
        }

        assertEquals(LibrarySort.LATEST_OPENED, repository.librarySort.first())
        assertEquals(GroupBy.NONE, repository.libraryGroupBy.first())
    }
}
