package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.library.listLibrary
import io.github.woxakv.koreaderlauncher.domain.scheduler.WidgetRefreshScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The Library tab's list: [books] already matched and sorted, cut into pages by the screen. */
data class LibraryTabState(
    val books: List<LibraryBook> = emptyList(),
    val query: String = "",
    val sort: LibrarySort = LibrarySort.LATEST_OPENED,
    /** The whole Library is empty, which is not the same as a search finding nothing. */
    val libraryEmpty: Boolean = true,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    library: LibraryRepository,
    scheduler: WidgetRefreshScheduler,
) : ViewModel() {

    init {
        // Only a Library widget used to start the first scan, which left the tab empty without one.
        viewModelScope.launch {
            val status = library.status.first()
            if (status.booksAccess && !status.scanned) scheduler.requestLibraryScan()
        }
    }

    private val query = MutableStateFlow("")
    private val sort = MutableStateFlow(LibrarySort.LATEST_OPENED)

    val state: StateFlow<LibraryTabState> = combine(library.books, query, sort) { books, query, sort ->
        LibraryTabState(listLibrary(books, query, sort), query, sort, libraryEmpty = books.isEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryTabState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onSortChange(value: LibrarySort) {
        sort.value = value
    }
}
