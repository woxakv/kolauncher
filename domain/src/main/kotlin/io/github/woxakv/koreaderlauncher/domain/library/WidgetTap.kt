package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/** What tapping an element of a Library widget does. An element without one does nothing. */
sealed interface WidgetTap {
    /** Open the book in KOReader at its saved page. */
    data class OpenBook(val path: String, val contentUri: String) : WidgetTap

    /** Open the launcher on the step where [target]'s folder is granted. */
    data class OpenAccess(val target: StorageTarget) : WidgetTap

    /** Open the Library tab inside the Stack with [key] of the Library grouped [by]. */
    data class OpenStack(val by: GroupBy, val key: String) : WidgetTap

    /** Open this widget's own settings. */
    data object OpenSettings : WidgetTap
}
