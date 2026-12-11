package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppListEntriesTest {

    private val reader = AppId("org.example.reader", "org.example.reader.Main", 0L)
    private val notes = AppId("org.example.notes", "org.example.notes.Main", 0L)
    private val gone = AppId("org.example.gone", "org.example.gone.Main", 0L)

    @Test
    fun `entries show the app's current label, a custom label first, and say when a slot is empty`() {
        val list = LauncherWidget.AppList(
            slots = listOf(AppSlot(reader), AppSlot(notes, customLabel = "Jot"), AppSlot()),
        )
        val apps = listOf(InstalledApp(reader, "Reader (renamed)"), InstalledApp(notes, "Notes"))

        assertEquals(
            listOf(
                AppListEntry.App(reader, "Reader (renamed)"),
                AppListEntry.App(notes, "Jot"),
                AppListEntry.Empty,
            ),
            list.entries(apps),
        )
    }

    @Test
    fun `a slot whose app is no longer installed is unavailable, keeping its custom label if any`() {
        val list = LauncherWidget.AppList(slots = listOf(AppSlot(gone), AppSlot(gone, customLabel = "Old")))

        assertEquals(
            listOf(
                AppListEntry.Unavailable(gone, "org.example.gone"),
                AppListEntry.Unavailable(gone, "Old"),
            ),
            list.entries(emptyList()),
        )
    }
}
