package io.github.woxakv.koreaderlauncher.presentation.page

import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.onboarding.HomeGesture
import io.github.woxakv.koreaderlauncher.domain.page.AddHostedWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.AddLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.LaunchWidgetAppUseCase
import io.github.woxakv.koreaderlauncher.domain.page.widget
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemToPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.MoveToPageResult
import io.github.woxakv.koreaderlauncher.domain.page.PageTarget
import io.github.woxakv.koreaderlauncher.domain.page.RemoveItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.ResizeItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.RestackItemUseCase
import io.github.woxakv.koreaderlauncher.domain.page.SetItemCardUseCase
import io.github.woxakv.koreaderlauncher.domain.page.SetItemSpacingUseCase
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.page.TurnPageUseCase
import io.github.woxakv.koreaderlauncher.domain.page.UpdateLauncherWidgetUseCase
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.PageStep
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.WidgetPlacement
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import io.github.woxakv.koreaderlauncher.domain.page.turnPage as turnFrom
import io.github.woxakv.koreaderlauncher.domain.page.withCurrentPage
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The current Page shown on the home screen, as laid out on the grid last measured, plus which item (if
 * any) is being edited. [page] is null until the stored layout has loaded.
 */
/** An item [itemId] of Page [pageId] picked up to be placed on another Page. */
data class Carry(val pageId: String, val itemId: String)

data class PageUiState(
    val page: Page? = null,
    val grid: GridSpec? = null,
    val cellSizeDp: Int = GridSettings.DEFAULT_CELL_SIZE_DP,
    val selectedItemId: String? = null,
    val pageCount: Int = 1,
    val pageIndex: Int = 0,
    /** The item picked up to move to another Page, until it is placed or cancelled. */
    val carrying: Carry? = null,
    val spacing: PageSpacing = PageSpacing(),
    /** Whether the hint about the home screen's gestures is still needed. */
    val showGestureHint: Boolean = false,
)

@HiltViewModel
class PageViewModel @Inject constructor(
    private val layoutRepository: PageLayoutRepository,
    private val launcherSettings: LauncherSettingsRepository,
    private val addLauncherWidget: AddLauncherWidgetUseCase,
    private val addHostedWidget: AddHostedWidgetUseCase,
    private val moveItem: MoveItemUseCase,
    private val moveItemToPage: MoveItemToPageUseCase,
    private val resizeItem: ResizeItemUseCase,
    private val removeItem: RemoveItemUseCase,
    private val restackItem: RestackItemUseCase,
    private val updateWidget: UpdateLauncherWidgetUseCase,
    private val setItemCard: SetItemCardUseCase,
    private val setItemSpacing: SetItemSpacingUseCase,
    private val turnPage: TurnPageUseCase,
    private val addPage: AddPageUseCase,
    private val launchWidgetApp: LaunchWidgetAppUseCase,
) : ViewModel() {

    private val messageChannel = Channel<Int>(Channel.BUFFERED)

    /** Short notices for the user, such as an item that could not move to another Page. */
    val messages = messageChannel.receiveAsFlow()

    private val measuredGrid = MutableStateFlow<GridSpec?>(null)
    private val selectedItemId = MutableStateFlow<String?>(null)

    /** The Page a swipe turned to, shown at once while the choice is still being saved. */
    private val turningToPageId = MutableStateFlow<String?>(null)
    private val carrying = MutableStateFlow<Carry?>(null)

    private val pageState = combine(
        layoutRepository.layout,
        launcherSettings.gridCellSizeDp,
        measuredGrid,
        selectedItemId,
        turningToPageId,
    ) { layout, cellSizeDp, grid, selected, turningTo ->
        val current = layout.pages.firstOrNull { it.id == turningTo } ?: layout.currentPage
        val page = layout.page(current.id, grid)
        PageUiState(
            page = page,
            grid = grid,
            cellSizeDp = cellSizeDp,
            selectedItemId = selected?.takeIf { id -> page?.items?.any { it.id == id } == true },
            pageCount = layout.pages.size,
            pageIndex = layout.pages.indexOf(current),
        )
    }

    val state: StateFlow<PageUiState> = combine(
        pageState,
        launcherSettings.pageSpacing,
        launcherSettings.learnedHomeGestures,
        carrying,
    ) { state, spacing, learned, carry ->
        state.copy(carrying = carry, spacing = spacing, showGestureHint = !learned.containsAll(HomeGesture.entries))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PageUiState())

    /** The user long-pressed the Page to edit it, add to it or open Settings. */
    fun onEditGesture() {
        viewModelScope.launch { launcherSettings.setHomeGestureLearned(HomeGesture.EDIT_PAGE) }
    }

    private val pageId: String? get() = state.value.page?.id

    /** The grid now on screen: [columns] x [rows] whole cells of [cellSizeDp]. */
    fun onGridMeasured(columns: Int, rows: Int, cellSizeDp: Int = state.value.cellSizeDp) {
        if (columns < 1 || rows < 1) return
        measuredGrid.value = GridSpec(columns, rows, cellSizeDp)
    }

    /**
     * A horizontal swipe: turns to the Page beside the current one by [step] and remembers it.
     * At the first or last Page there is nowhere to turn, so [onEdge] gets [PageTurn.PastFirst] or
     * [PageTurn.PastLast]; an edge action (such as launching a chosen app) hooks in there.
     */
    fun onSwipe(step: PageStep, onEdge: (PageTurn) -> Unit = {}) {
        viewModelScope.launch {
            // Show the turn first: saving it writes to disk, and the slide must not wait for that.
            val shown = layoutRepository.layout.first().let { layout ->
                turningToPageId.value?.let { layout.withCurrentPage(it) } ?: layout
            }
            val turn = shown.turnFrom(step)
            if (turn is PageTurn.ToPage) {
                turningToPageId.value = turn.pageId
                selectedItemId.value = null
            }
            val saved = turnPage(step)
            when (saved) {
                is PageTurn.ToPage -> {
                    withTimeoutOrNull(2_000) { layoutRepository.layout.first { it.currentPageId == saved.pageId } }
                    if (turningToPageId.value == saved.pageId) turningToPageId.value = null
                }
                PageTurn.PastFirst, PageTurn.PastLast -> onEdge(saved)
            }
        }
    }

    fun onSelectItem(itemId: String?) {
        selectedItemId.value = itemId
    }

    /** Adds [widget] at [at] (or the first free cell) and selects it for editing. */
    fun onAddLauncherWidget(widget: LauncherWidget, at: GridPosition?) = editCurrentPage { target ->
        addLauncherWidget(target, widget, at)?.let { selectedItemId.value = it }
    }

    /** Places a widget the picker has bound (and configured); see HostedWidgetFlow. */
    fun onAddHostedWidget(placement: WidgetPlacement) = editCurrentPage { target ->
        addHostedWidget(target, placement.widget, placement.minWidthDp, placement.minHeightDp, placement.at)
            ?.let { selectedItemId.value = it }
    }

    fun onMoveItem(itemId: String, col: Int, row: Int) = editCurrentPage { target ->
        moveItem(target.item(itemId), col, row)
    }

    /** Adds an empty Page at the end; [messages] says so, as the Page shown does not change. */
    fun onAddPage() {
        viewModelScope.launch {
            addPage()
            messageChannel.send(R.string.page_added)
        }
    }

    /** Picks the item [itemId] up: swipe to another Page, then [onPlaceCarried] puts it down there. */
    fun onStartCarry(itemId: String) {
        val page = state.value.page ?: return
        if (page.items.none { it.id == itemId }) return
        carrying.value = Carry(page.id, itemId)
        selectedItemId.value = null
    }

    fun onCancelCarry() {
        carrying.value = null
    }

    /**
     * Puts the carried item on the Page now shown, at the free cell nearest where it was. On its own Page
     * it just stays. When there is no room it stays carried and [messages] says so.
     */
    fun onPlaceCarried() {
        val carry = carrying.value ?: return
        val target = pageId ?: return
        if (target == carry.pageId) {
            carrying.value = null
            return
        }
        viewModelScope.launch {
            when (moveItemToPage(PageTarget(carry.pageId, measuredGrid.value), carry.itemId, target)) {
                MoveToPageResult.MOVED -> {
                    carrying.value = null
                    selectedItemId.value = carry.itemId
                }
                MoveToPageResult.NO_ROOM -> messageChannel.send(R.string.no_room)
            }
        }
    }

    fun onResizeItem(itemId: String, spanX: Int, spanY: Int) = editCurrentPage { target ->
        resizeItem(target.item(itemId), spanX, spanY)
    }

    fun onRemoveItem(itemId: String) = editCurrentPage { target ->
        if (selectedItemId.value == itemId) selectedItemId.value = null
        removeItem(target.item(itemId))
    }

    fun onRestackItem(itemId: String, action: StackingAction) = editCurrentPage { target ->
        restackItem(target.item(itemId), action)
    }

    /**
     * Changes the Launcher widget [itemId]'s own settings. [onUpdateWidget] with a type changes one
     * widget type only.
     */
    /** Draws the item [itemId] as a card, or plain again. */
    fun onSetItemCard(itemId: String, card: Boolean) = editCurrentPage { target ->
        setItemCard(target.item(itemId), card)
    }

    /** Gives the item [itemId] its own External and Gap spacing; a null value follows the global one. */
    fun onSetItemSpacing(itemId: String, spacing: WidgetSpacing) = editCurrentPage { target ->
        setItemSpacing(target.item(itemId), spacing)
    }

    fun onUpdateWidget(itemId: String, transform: (LauncherWidget) -> LauncherWidget) = editCurrentPage { target ->
        updateWidget(target.item(itemId), transform)
    }

    /**
     * Opens the app chosen for a tap on the Launcher widget [itemId]. False when none is chosen, so the caller can open the system's own screen.
     */
    fun onWidgetAppTapped(itemId: String): Boolean =
        launchWidgetApp(state.value.page?.widget<LauncherWidget>(itemId))

    private fun editCurrentPage(block: suspend (PageTarget) -> Unit) {
        val target = PageTarget(pageId ?: return, measuredGrid.value)
        viewModelScope.launch { block(target) }
    }
}

/** [PageViewModel.onUpdateWidget] for one widget type: any other widget is left alone. */
inline fun <reified T : LauncherWidget> PageViewModel.onUpdateWidget(itemId: String, crossinline transform: (T) -> T) =
    onUpdateWidget(itemId) { widget -> if (widget is T) transform(widget) else widget }
