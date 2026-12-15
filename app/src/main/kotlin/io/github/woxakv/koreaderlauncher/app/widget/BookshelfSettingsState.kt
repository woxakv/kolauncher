package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfFilter
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.SetBarSize
import io.github.woxakv.koreaderlauncher.domain.library.StatusFilter

/* How one Bookshelf's settings are kept in its Glance state. Nothing stored means the default. */

// The presets a layout was kept as before rows and columns were free; still read, never written.
private val LEGACY_LAYOUT = stringPreferencesKey("bookshelf_layout")
private val ROWS = intPreferencesKey("bookshelf_rows")
private val COLUMNS = intPreferencesKey("bookshelf_columns")
private val ORDER = stringPreferencesKey("bookshelf_order")
private val STATUS = stringPreferencesKey("bookshelf_status")
private val MIN_RATING = intPreferencesKey("bookshelf_min_rating")
private val HIDE_FINISHED = booleanPreferencesKey("bookshelf_hide_finished")
// At most one of these four is stored.
private val AUTHOR = stringPreferencesKey("bookshelf_filter_author")
private val SERIES = stringPreferencesKey("bookshelf_filter_series")
private val COLLECTION = stringPreferencesKey("bookshelf_filter_collection")
private val FOLDER = stringPreferencesKey("bookshelf_filter_folder")
private val GROUP_BY = stringPreferencesKey("bookshelf_group_by")
private val SHOW_HEADING = booleanPreferencesKey("bookshelf_show_heading")
private val HEADING_TEXT = stringPreferencesKey("bookshelf_heading_text")
private val SHOW_SET_BAR = booleanPreferencesKey("bookshelf_show_set_bar")
private val SET_BAR_SIZE = stringPreferencesKey("bookshelf_set_bar_size")
private val COVER_SIZE = stringPreferencesKey("bookshelf_cover_size")

internal fun Preferences.toBookshelfSettings(): BookshelfSettings {
    val defaults = BookshelfSettings()
    return BookshelfSettings(
        layout = layout() ?: defaults.layout,
        order = enumNamed(this[ORDER], defaults.order),
        hideFinished = this[HIDE_FINISHED] ?: defaults.hideFinished,
        status = enumNamed(this[STATUS], defaults.status),
        minRating = (this[MIN_RATING] ?: defaults.minRating).coerceIn(0, 5),
        filter = this[AUTHOR]?.let(BookshelfFilter::Author) ?: this[SERIES]?.let(BookshelfFilter::Series) ?:
            this[COLLECTION]?.let(BookshelfFilter::Collection) ?: this[FOLDER]?.let(BookshelfFilter::Folder),
        showHeading = this[SHOW_HEADING] ?: defaults.showHeading,
        headingText = this[HEADING_TEXT] ?: defaults.headingText,
        showSetBar = this[SHOW_SET_BAR] ?: defaults.showSetBar,
        setBarSize = enumNamed(this[SET_BAR_SIZE], defaults.setBarSize),
        coverSize = enumNamed(this[COVER_SIZE], defaults.coverSize),
        groupBy = enumNamed(this[GROUP_BY], defaults.groupBy),
    )
}

internal fun MutablePreferences.putBookshelfSettings(settings: BookshelfSettings) {
    this[ROWS] = settings.layout.rows
    this[COLUMNS] = settings.layout.columns
    this[ORDER] = settings.order.name
    this[HIDE_FINISHED] = settings.hideFinished
    this[STATUS] = settings.status.name
    this[MIN_RATING] = settings.minRating
    remove(AUTHOR)
    remove(SERIES)
    remove(COLLECTION)
    remove(FOLDER)
    when (val filter = settings.filter) {
        is BookshelfFilter.Author -> this[AUTHOR] = filter.name
        is BookshelfFilter.Series -> this[SERIES] = filter.name
        is BookshelfFilter.Collection -> this[COLLECTION] = filter.name
        is BookshelfFilter.Folder -> this[FOLDER] = filter.name
        null -> Unit
    }
    this[SHOW_HEADING] = settings.showHeading
    this[HEADING_TEXT] = settings.headingText
    this[SHOW_SET_BAR] = settings.showSetBar
    this[SET_BAR_SIZE] = settings.setBarSize.name
    this[COVER_SIZE] = settings.coverSize.name
    this[GROUP_BY] = settings.groupBy.name
}

private fun Preferences.layout(): BookshelfLayout? {
    val rows = this[ROWS]
    val columns = this[COLUMNS]
    if (rows != null && columns != null) return BookshelfLayout(rows, columns).coerced()
    return when (this[LEGACY_LAYOUT]) {
        "ONE_BY_FOUR" -> BookshelfLayout(1, 4)
        "TWO_BY_FOUR" -> BookshelfLayout(2, 4)
        "TWO_BY_TWO" -> BookshelfLayout(2, 2)
        else -> null
    }
}

private inline fun <reified T : Enum<T>> enumNamed(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
