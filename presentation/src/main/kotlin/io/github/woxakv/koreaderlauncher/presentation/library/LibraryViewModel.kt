package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.library.BookStack
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.library.LibraryStacks
import io.github.woxakv.koreaderlauncher.domain.library.StackName
import io.github.woxakv.koreaderlauncher.domain.library.listLibrary
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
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
    /** How the tab gathers books into Stacks; None is the flat list. */
    val groupBy: GroupBy = GroupBy.NONE,
    /** The Stacks to show: the top ones, or those inside the open Stack (a folder's subfolders). Empty while searching. */
    val stacks: List<BookStack> = emptyList(),
    /** The name of the open Stack, or null at the top. */
    val stackTitle: StackName? = null,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    library: LibraryRepository,
    scheduler: WidgetRefreshScheduler,
    private val settings: LauncherSettingsRepository,
    private val search: LibrarySearch,
) : ViewModel() {

    init {
        // Only a Library widget used to start the first scan, which left the tab empty without one.
        viewModelScope.launch {
            val status = library.status.first()
            if (status.booksAccess && !status.scanned) scheduler.requestLibraryScan()
        }
    }

    private val query = search.query

    private val sort = settings.librarySort

    /** The Group by a widget tap asked for on this visit; the saved one is untouched and returns next time. */
    private val widgetGroupBy = MutableStateFlow<GroupBy?>(null)

    private val groupBy = combine(widgetGroupBy, settings.libraryGroupBy) { widget, saved -> widget ?: saved }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GroupBy.NONE)

    /** The key of the open Stack (a folder's path), or null at the top. */
    private val openStack = MutableStateFlow<String?>(null)

    val state: StateFlow<LibraryTabState> = combine(
        combine(library.books, query, sort) { books, query, sort -> Triple(books, query, sort) },
        groupBy,
        openStack,
    ) { (books, query, sort), by, open ->
        val sorted = listLibrary(books, query, sort)
        if (by == GroupBy.NONE || query.isNotBlank()) {
            // Searching lists the matching books, wherever they are.
            return@combine LibraryTabState(sorted, query, sort, books.isEmpty(), by)
        }
        // The Stacks follow the sort: the covers on top are the first books in it.
        val ordered = listLibrary(books, "", sort)
        val top = LibraryStacks.stacks(ordered, by)
        if (open == null) return@combine LibraryTabState(emptyList(), query, sort, books.isEmpty(), by, top)
        val inside = LibraryStacks.open(ordered, by, open)
        val title = top.firstOrNull { it.key == open }?.name ?: StackName.Named(open.substringAfterLast('/'))
        LibraryTabState(inside.books, query, sort, books.isEmpty(), by, inside.stacks, title)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryTabState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onSortChange(value: LibrarySort) {
        viewModelScope.launch { settings.setLibrarySort(value) }
    }

    /** Gathers the Library into Stacks, or back into the flat list; closes any open Stack. */
    fun onGroupByChange(value: GroupBy) {
        widgetGroupBy.value = null
        viewModelScope.launch { settings.setLibraryGroupBy(value) }
        openStack.value = null
    }

    /** Opens the Stack with [key] of the current grouping. */
    fun onOpenStack(key: String) {
        openStack.value = key
    }

    /** A widget's tap: opens the Stack with [key] of the Library grouped [by]. */
    fun onOpenStackFrom(by: GroupBy, key: String) {
        query.value = ""
        widgetGroupBy.value = by
        openStack.value = key
    }

    /** Goes up one level: a folder to its parent, any other Stack to the top. False when already at the top. */
    fun onBack(): Boolean {
        val open = openStack.value ?: return false
        openStack.value = if (groupBy.value == GroupBy.FOLDER && '/' in open) open.substringBeforeLast('/') else null
        return true
    }
}
