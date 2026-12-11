package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetGroupingTest {

    private fun widget(appLabel: String, label: String, pkg: String = "pkg.${appLabel.lowercase()}", userSerial: Long = 0) =
        WidgetProviderInfo(
            provider = WidgetProvider(pkg, "$pkg.$label", userSerial),
            label = label,
            appLabel = appLabel,
            minWidthDp = 40,
            minHeightDp = 40,
        )

    @Test
    fun `widgets are grouped by app, apps and widgets in alphabetical order`() {
        val groups = groupWidgetsByApp(
            listOf(widget("Weather", "Today"), widget("calendar", "Month"), widget("Weather", "Forecast")),
            ownPackage = "me",
        )

        assertEquals(listOf("calendar", "Weather"), groups.map { it.appLabel })
        assertEquals(listOf("Forecast", "Today"), groups[1].widgets.map { it.label })
    }

    @Test
    fun `this app's Reading widgets come first`() {
        val groups = groupWidgetsByApp(
            listOf(widget("Alarm", "Next"), widget("Zed", "Stats", pkg = "me"), widget("Zed", "Currently Reading", pkg = "me")),
            ownPackage = "me",
        )

        assertEquals(listOf("me", "pkg.alarm"), groups.map { it.packageName })
        assertEquals(listOf("Currently Reading", "Stats"), groups[0].widgets.map { it.label })
    }

    @Test
    fun `the same app in another profile is its own group`() {
        val groups = groupWidgetsByApp(
            listOf(widget("Mail", "Inbox"), widget("Mail", "Inbox", userSerial = 10)),
            ownPackage = "me",
        )

        assertEquals(listOf(0L, 10L), groups.map { it.userSerial })
    }

    @Test
    fun `a query keeps widgets whose own or app label matches`() {
        val groups = groupWidgetsByApp(
            listOf(widget("Weather", "Today"), widget("Calendar", "Month"), widget("Calendar", "Agenda")),
            ownPackage = "me",
            query = "mon",
        )

        assertEquals(listOf("Calendar"), groups.map { it.appLabel })
        assertEquals(listOf("Month"), groups.single().widgets.map { it.label })
        assertEquals(
            listOf("Weather"),
            groupWidgetsByApp(listOf(widget("Weather", "Today")), "me", query = "weath").map { it.appLabel },
        )
    }

    @Test
    fun `each group has a stable string key`() {
        val group = groupWidgetsByApp(listOf(widget("Mail", "Inbox", userSerial = 10)), "me").single()

        assertEquals("pkg.mail/10", group.key)
    }
}
