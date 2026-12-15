package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfFilter
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.SetBarSize
import org.junit.Assert.assertEquals
import org.junit.Test

class BookshelfSettingsStateTest {
    private val legacy = stringPreferencesKey("bookshelf_layout")

    @Test
    fun `a Bookshelf nobody configured is 1x4`() {
        assertEquals(BookshelfLayout(1, 4), emptyPreferences().toBookshelfSettings().layout)
    }

    @Test
    fun `a Bookshelf saved with a preset keeps that layout`() {
        val shown = listOf("ONE_BY_FOUR", "TWO_BY_FOUR", "TWO_BY_TWO").map {
            mutablePreferencesOf(legacy to it).toBookshelfSettings().layout
        }

        assertEquals(listOf(BookshelfLayout(1, 4), BookshelfLayout(2, 4), BookshelfLayout(2, 2)), shown)
    }

    @Test
    fun `rows and columns are kept as chosen, and win over a preset left from before`() {
        val prefs = mutablePreferencesOf(legacy to "TWO_BY_TWO")
        prefs.putBookshelfSettings(BookshelfSettings(layout = BookshelfLayout(8, 8)))

        assertEquals(BookshelfLayout(8, 8), prefs.toBookshelfSettings().layout)
    }

    @Test
    fun `stored rows and columns out of range are held to the limits`() {
        val prefs = mutablePreferencesOf()
        prefs.putBookshelfSettings(BookshelfSettings(layout = BookshelfLayout(12, 0)))

        assertEquals(BookshelfLayout(8, 1), prefs.toBookshelfSettings().layout)
    }

    @Test
    fun `a Bookshelf saved before the set bar options shows a small bar`() {
        val settings = mutablePreferencesOf(legacy to "TWO_BY_TWO").toBookshelfSettings()

        assertEquals(true, settings.showSetBar)
        assertEquals(SetBarSize.SMALL, settings.setBarSize)
    }

    @Test
    fun `the set bar options are kept as chosen`() {
        val prefs = mutablePreferencesOf()
        prefs.putBookshelfSettings(BookshelfSettings(showSetBar = false, setBarSize = SetBarSize.BIG))

        val settings = prefs.toBookshelfSettings()
        assertEquals(false, settings.showSetBar)
        assertEquals(SetBarSize.BIG, settings.setBarSize)
    }

    @Test
    fun `a Bookshelf nobody configured shows books, not stacks`() {
        assertEquals(GroupBy.NONE, emptyPreferences().toBookshelfSettings().groupBy)
    }

    @Test
    fun `Group by and the Folder filter are kept as chosen`() {
        val prefs = mutablePreferencesOf()
        prefs.putBookshelfSettings(BookshelfSettings(groupBy = GroupBy.SERIES, filter = BookshelfFilter.Folder("Fiction/Sci-fi")))

        val settings = prefs.toBookshelfSettings()
        assertEquals(GroupBy.SERIES, settings.groupBy)
        assertEquals(BookshelfFilter.Folder("Fiction/Sci-fi"), settings.filter)
    }

    @Test
    fun `choosing another filter drops the Folder filter`() {
        val prefs = mutablePreferencesOf()
        prefs.putBookshelfSettings(BookshelfSettings(filter = BookshelfFilter.Folder("Fiction")))
        prefs.putBookshelfSettings(BookshelfSettings(filter = BookshelfFilter.Author("Le Guin")))

        assertEquals(BookshelfFilter.Author("Le Guin"), prefs.toBookshelfSettings().filter)
    }
}
