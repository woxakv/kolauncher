package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageNames
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class HostedWidgetPersistenceTest {

    private val dataStore = File.createTempFile("hosted_widget_test", ".preferences_pb")
        .apply { deleteOnExit() }
        .let { file -> PreferenceDataStoreFactory.create(produceFile = { file }) }

    @Test
    fun `a Hosted widget survives a restart`() = runTest {
        val widget = HostedWidget(42, WidgetProvider("com.example.weather", "com.example.weather.Widget", userSerial = 10))
        val layout = PageLayout(
            pages = listOf(
                Page("home", "Home", listOf(PageItem("w", col = 1, row = 2, spanX = 4, spanY = 3, zIndex = 2, widget = widget))),
            ),
        )

        PageLayoutLocalDataSource(dataStore, PageNames.English).update { layout }

        assertEquals(layout, PageLayoutLocalDataSource(dataStore, PageNames.English).layout.first())
    }
}
