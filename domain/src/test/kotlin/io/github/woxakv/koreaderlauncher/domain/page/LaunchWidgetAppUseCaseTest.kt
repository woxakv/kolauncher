package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppActions
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchWidgetAppUseCaseTest {

    private class RecordingAppActions : AppActions {
        val launched = mutableListOf<AppId>()
        override fun launch(app: AppId) { launched += app }
        override fun openAppInfo(app: AppId) = Unit
        override fun uninstall(app: AppId) = Unit
    }

    private val actions = RecordingAppActions()
    private val launchWidgetApp = LaunchWidgetAppUseCase(actions)

    private val alarms = AppId("org.example.alarms", "org.example.alarms.Main", 0L)
    private val calendar = AppId("org.example.calendar", "org.example.calendar.Main", 0L)
    private val wellbeing = AppId("org.example.wellbeing", "org.example.wellbeing.Main", 0L)

    @Test
    fun `a Clock opens its chosen app`() {
        assertTrue(launchWidgetApp(LauncherWidget.Clock(app = alarms)))
        assertEquals(listOf(alarms), actions.launched)
    }

    @Test
    fun `with no app chosen, nothing launches and the caller opens the system screen`() {
        assertFalse(launchWidgetApp(LauncherWidget.Clock()))
        assertFalse(launchWidgetApp(null))
        assertEquals(emptyList<AppId>(), actions.launched)
    }

    @Test
    fun `an App List has no app of its own`() {
        assertFalse(launchWidgetApp(LauncherWidget.AppList()))
    }
}
