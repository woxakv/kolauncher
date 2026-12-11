package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.page.AddPagePresetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.PagePreset
import io.github.woxakv.koreaderlauncher.domain.page.MovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.RemovePageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RenamePageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One Page as listed in Settings. */
data class PageRow(
    val id: String,
    val name: String,
    val widgetCount: Int,
    val isCurrent: Boolean,
)

/** The Pages section of Settings: add, remove, rename and reorder Pages. */
@HiltViewModel
class PagesSettingsViewModel @Inject constructor(
    layoutRepository: PageLayoutRepository,
    private val addPage: AddPageUseCase,
    private val addPagePreset: AddPagePresetUseCase,
    private val removePage: RemovePageUseCase,
    private val renamePage: RenamePageUseCase,
    private val movePage: MovePageUseCase,
) : ViewModel() {

    val pages: StateFlow<List<PageRow>> = layoutRepository.layout
        .map { layout ->
            val currentId = layout.currentPage.id
            layout.pages.map { PageRow(it.id, it.name, it.items.size, isCurrent = it.id == currentId) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onAddPage() {
        _notice.value = null
        viewModelScope.launch { addPage() }
    }

    private val _notice = MutableStateFlow<String?>(null)

    /** What the last preset could not do, until it is dismissed. */
    val notice: StateFlow<String?> = _notice.asStateFlow()

    fun onAddPreset(preset: PagePreset) {
        _notice.value = null
        viewModelScope.launch {
            val result = addPagePreset(preset)
            _notice.value = if (result.skipped > 0) {
                "${result.skipped} widget${if (result.skipped > 1) "s" else ""} could not be added without asking: " +
                    "add them from the Page menu."
            } else {
                null
            }
        }
    }

    fun onNoticeDismissed() {
        _notice.value = null
    }

    /** Removes [pageId] and its widgets. The only Page is kept. */
    fun onRemovePage(pageId: String) {
        viewModelScope.launch { removePage(pageId) }
    }

    fun onRenamePage(pageId: String, name: String) {
        viewModelScope.launch { renamePage(pageId, name) }
    }

    /** Moves [pageId] [by] places: -1 is up (earlier), +1 is down (later). */
    fun onMovePage(pageId: String, by: Int) {
        val index = pages.value.indexOfFirst { it.id == pageId }
        if (index < 0) return
        viewModelScope.launch { movePage(pageId, toIndex = index + by) }
    }
}
