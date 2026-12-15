package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.presentation.FakeUserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetPickerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val weather = widgetInfo("Weather", "Today", minWidthDp = 250, minHeightDp = 100)
    private val stats = widgetInfo("KoLauncher", "Reading Stats", packageName = OWN_PACKAGE)
    private val notes = widgetInfo("Notes", "Note", needsConfiguration = true)
    private val host = FakeWidgetHost(providers = listOf(weather, notes, stats))
    private val profiles = FakeUserProfilesRepository()
    private val viewModel by lazy { WidgetPickerViewModel(host, OWN_PACKAGE, profiles) }

    private fun TestScope.placements(): List<WidgetPlacement> {
        val received = mutableListOf<WidgetPlacement>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.placements.collect { received += it } }
        backgroundScope.launch { viewModel.state.collect {} }
        return received
    }

    @Test
    fun `opening the picker lists widgets grouped by app, this app's Reading widgets first`() = runTest {
        placements()

        viewModel.onOpen(GridPosition(0, 3))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.visible)
        assertEquals(listOf("KoLauncher", "Notes", "Weather"), state.groups.map { it.appLabel })
    }

    private val workProfile = UserProfile(serial = 10, type = ProfileType.WORK, isPaused = false)
    private val personalMail = widgetInfo("Mail", "Inbox")
    private val workMail = widgetInfo("Mail", "Inbox", userSerial = 10)

    @Test
    fun `with a work profile the picker has Personal and Work tabs, and each shows its own widgets`() = runTest {
        placements()
        profiles.profiles.value = profiles.profiles.value + workProfile
        host.providers = listOf(personalMail, workMail, weather)

        viewModel.onOpen(null)
        advanceUntilIdle()

        var state = viewModel.state.value
        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.WORK), state.tabs)
        assertEquals(ProfileType.PERSONAL, state.selectedTab)
        assertEquals(listOf(0L, 0L), state.groups.map { it.userSerial })

        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()

        state = viewModel.state.value
        assertEquals(ProfileType.WORK, state.selectedTab)
        assertEquals(listOf(10L), state.groups.map { it.userSerial })
    }

    @Test
    fun `a search looks in every profile, and each group says which profile it is from`() = runTest {
        placements()
        profiles.profiles.value = profiles.profiles.value + workProfile
        host.providers = listOf(personalMail, workMail, weather)
        viewModel.onOpen(null)
        advanceUntilIdle()

        viewModel.onQueryChange("inbox")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.searchesAllProfiles)
        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.WORK), state.groups.map { it.profile })
    }

    @Test
    fun `with one profile there are no tabs and every widget is listed`() = runTest {
        placements()
        viewModel.onOpen(null)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.tabs.isEmpty())
        assertFalse(state.searchesAllProfiles)
        assertEquals(3, state.groups.size)
    }

    @Test
    fun `opening the picker again starts on Personal`() = runTest {
        placements()
        profiles.profiles.value = profiles.profiles.value + workProfile
        host.providers = listOf(personalMail, workMail)
        viewModel.onOpen(null)
        viewModel.onTabSelected(ProfileType.WORK)
        advanceUntilIdle()

        viewModel.onDismiss()
        viewModel.onOpen(null)
        advanceUntilIdle()

        assertEquals(ProfileType.PERSONAL, viewModel.state.value.selectedTab)
    }

    @Test
    fun `dismissing the picker, as a Home press does, closes it`() = runTest {
        placements()
        viewModel.onOpen(GridPosition(0, 3))
        advanceUntilIdle()

        viewModel.onDismiss()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.visible)
    }

    @Test
    fun `searching narrows the list`() = runTest {
        placements()
        viewModel.onOpen(null)

        viewModel.onQueryChange("tod")
        advanceUntilIdle()

        assertEquals(listOf("Weather"), viewModel.state.value.groups.map { it.appLabel })
    }

    @Test
    fun `a widget that may be bound straight away is placed at the long-pressed cell`() = runTest {
        val placed = placements()
        viewModel.onOpen(GridPosition(2, 4))

        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()

        val placement = placed.single()
        assertEquals(weather.provider, placement.widget.provider)
        assertEquals(GridPosition(2, 4), placement.at)
        assertEquals(250 to 100, placement.minWidthDp to placement.minHeightDp)
        assertEquals(setOf(placement.widget.appWidgetId), host.allocatedIds())
        assertFalse(viewModel.state.value.visible)
    }

    @Test
    fun `a widget that needs permission asks for it, and is placed once the user allows it`() = runTest {
        val placed = placements()
        host.bindAllowed = false
        viewModel.onOpen(null)

        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()
        val request = viewModel.state.value.request as WidgetHostRequest.AskBindPermission
        assertEquals(weather.provider, request.provider)
        assertTrue(placed.isEmpty())

        viewModel.onRequestLaunched()
        host.userAllowsBind(request.appWidgetId, request.provider)
        viewModel.onBindResult()
        advanceUntilIdle()

        assertEquals(HostedWidget(request.appWidgetId, weather.provider), placed.single().widget)
        assertNull(viewModel.state.value.request)
    }

    @Test
    fun `refusing permission frees the widget id and places nothing`() = runTest {
        val placed = placements()
        host.bindAllowed = false
        viewModel.onOpen(null)
        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()
        viewModel.onRequestLaunched()

        viewModel.onBindResult()
        advanceUntilIdle()

        assertTrue(placed.isEmpty())
        assertEquals(emptySet<Int>(), host.allocatedIds())
    }

    @Test
    fun `a widget with a configuration screen is placed only once it is configured`() = runTest {
        val placed = placements()
        viewModel.onOpen(null)

        viewModel.onWidgetChosen(notes)
        advanceUntilIdle()
        val request = viewModel.state.value.request as WidgetHostRequest.Configure
        assertTrue(placed.isEmpty())

        viewModel.onRequestLaunched()
        viewModel.onConfigureResult(configured = true)
        advanceUntilIdle()

        assertEquals(request.appWidgetId, placed.single().widget.appWidgetId)
    }

    @Test
    fun `cancelling configuration frees the widget id`() = runTest {
        val placed = placements()
        viewModel.onOpen(null)
        viewModel.onWidgetChosen(notes)
        advanceUntilIdle()
        viewModel.onRequestLaunched()

        viewModel.onConfigureResult(configured = false)
        advanceUntilIdle()

        assertTrue(placed.isEmpty())
        assertEquals(emptySet<Int>(), host.allocatedIds())
    }

    @Test
    fun `a request is handed to the screen once`() = runTest {
        placements()
        host.bindAllowed = false
        viewModel.onOpen(null)
        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()

        viewModel.onRequestLaunched()
        advanceUntilIdle()

        assertNull(viewModel.state.value.request)
    }

    @Test
    fun `Configure is offered only for placed widgets with a configuration screen`() = runTest {
        host.configurableIds += 7

        assertTrue(viewModel.canReconfigure(7))
        assertFalse(viewModel.canReconfigure(8))
    }

    @Test
    fun `reconfiguring a placed widget opens its configuration screen and places nothing new`() = runTest {
        val placed = placements()
        viewModel.onOpen(null)
        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()
        val appWidgetId = placed.single().widget.appWidgetId

        viewModel.onReconfigure(appWidgetId)
        advanceUntilIdle()
        assertEquals(WidgetHostRequest.Configure(appWidgetId), viewModel.state.value.request)

        viewModel.onRequestLaunched()
        viewModel.onConfigureResult(configured = true)
        advanceUntilIdle()

        assertEquals(1, placed.size)
    }

    @Test
    fun `cancelling a reconfigure keeps the widget`() = runTest {
        val placed = placements()
        viewModel.onOpen(null)
        viewModel.onWidgetChosen(weather)
        advanceUntilIdle()
        val appWidgetId = placed.single().widget.appWidgetId

        viewModel.onReconfigure(appWidgetId)
        viewModel.onRequestLaunched()
        viewModel.onConfigureResult(configured = false)
        advanceUntilIdle()

        assertEquals(setOf(appWidgetId), host.allocatedIds())
    }

    @Test
    fun `a stray result with nothing pending does nothing`() = runTest {
        val placed = placements()

        viewModel.onBindResult()
        viewModel.onConfigureResult(configured = true)
        advanceUntilIdle()

        assertTrue(placed.isEmpty())
    }

    private companion object {
        const val OWN_PACKAGE = "io.github.woxakv.koreaderlauncher"
    }
}
