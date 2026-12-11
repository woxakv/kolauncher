package io.github.woxakv.koreaderlauncher.app.widget

import androidx.work.Data
import androidx.work.workDataOf

/** What a [WidgetRefreshWorker] run refreshes. */
enum class RefreshMode {
    /** Every Reading widget, with a check of the Books folder. */
    ALL,

    /** Only the widgets that show the Library, with a check of the Books folder. */
    LIBRARY_RESCAN,

    /** Only the widgets that show the Library, re-reading history and progress. */
    LIBRARY_READING,

    /** Only the Word of the day widgets. */
    WORD_OF_THE_DAY,
    ;

    fun toInputData(): Data = workDataOf(KEY to name)

    companion object {
        private const val KEY = "refresh_mode"

        fun from(data: Data): RefreshMode = entries.firstOrNull { it.name == data.getString(KEY) } ?: ALL
    }
}
