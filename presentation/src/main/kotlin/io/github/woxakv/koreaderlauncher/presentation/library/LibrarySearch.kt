package io.github.woxakv.koreaderlauncher.presentation.library

import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The Library tab's search text, kept while the launcher runs so leaving the tab and coming back
 * finds it again. It is not stored: closing the launcher clears it, so an old search never hides
 * the books after a restart.
 */
@Singleton
class LibrarySearch @Inject constructor() {
    val query = MutableStateFlow("")
}
