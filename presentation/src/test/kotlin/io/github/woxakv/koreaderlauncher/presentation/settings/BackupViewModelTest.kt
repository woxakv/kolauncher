package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.domain.backup.BackupImportResult
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import io.github.woxakv.koreaderlauncher.domain.backup.BackupWidget
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetRestorer
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val provider = WidgetProvider("org.example", "org.example.Clock", 0L)
    private var restored = BackupImportResult.Restored(
        missingFonts = listOf("Literata"),
        chooseBackground = true,
        widgets = listOf(BackupWidget("Clock", "home", PageItem("c", 0, 0, 2, 2, 0, HostedWidget(0, provider)))),
    )

    private val manager = object : BackupManager {
        override suspend fun export() = "exported"
        override suspend fun import(text: String): BackupImportResult = restored
        override suspend fun validate(text: String): BackupImportResult.Rejected? = null
        override suspend fun replacesWidgets(text: String) = true
    }
    private val files = object : BackupFiles {
        override suspend fun read(uri: String) = "backup"
        override suspend fun write(uri: String, text: String) = true
    }
    private val host = object : WidgetHost by WidgetHost.None {
        override fun installedProviders() = listOf(WidgetProviderInfo(provider, "Clock", "Example", 40, 40))
        override fun allocateId() = 7
    }
    private val pages = object : PageLayoutRepository {
        override val layout = MutableStateFlow(PageLayout(listOf(Page("home", "Home"))))
        override suspend fun update(transform: (PageLayout) -> PageLayout) { layout.value = transform(layout.value) }
    }
    private val settings = object : WidgetSettingsStore {
        override suspend fun read(widget: HostedWidget) = emptyMap<String, Any>()
        override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = BackupViewModel(manager, files, WidgetRestorer(host, pages, settings))

    @Test
    fun `the confirmation says the widgets will be replaced`() = runTest {
        val viewModel = viewModel()

        viewModel.onImportFilePicked("uri")
        advanceUntilIdle()

        assertTrue(viewModel.confirmingImport.value)
        assertTrue(viewModel.replacesWidgets.value)
    }

    @Test
    fun `the result is shown once the widgets are dealt with`() = runTest {
        val viewModel = viewModel()
        viewModel.onImportFilePicked("uri")
        advanceUntilIdle()

        viewModel.onImportConfirmed()
        advanceUntilIdle()

        assertEquals(7, viewModel.permissionRequest.value?.appWidgetId)
        assertNull(viewModel.message.value)

        // The user refuses.
        viewModel.onPermissionRequestLaunched()
        viewModel.onPermissionResult()
        advanceUntilIdle()

        assertEquals(
            BackupMessage.Restored(listOf("Literata"), chooseBackground = true, missingWidgets = listOf("Clock")),
            viewModel.message.value,
        )
    }
}
