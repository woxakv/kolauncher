package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.gestures.stepPage
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyHandler
import androidx.activity.compose.BackHandler
import io.github.woxakv.koreaderlauncher.designsystem.components.KoEditBar
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.woxakv.koreaderlauncher.domain.page.EditBarSide
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.PageStep
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalSlideBetweenPages
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.domain.page.editBarSide
import io.github.woxakv.koreaderlauncher.domain.page.item
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.HostedWidgetFlow
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.WidgetPickerViewModel

/**
 * The current Page: one home screen, holding the widget grid ([PageGrid]). Long-pressing outside
 * the grid opens Settings; long-pressing an empty cell offers to add a widget or open Settings.
 * Swiping sideways turns to the next or previous Page; dragging the selected item past the left or right
 * edge of the grid moves it there.
 *
 * What each widget type draws, does on a tap and offers in its options is in PageItems.kt.
 *
 * [onSwipePastEdge] gets [PageTurn.PastFirst] or [PageTurn.PastLast] when the user swipes back
 * from the first Page or on from the last one, where there is no Page to turn to.
 *
 * [onDoubleTap] fires on a double-tap on empty space (a margin or an empty cell) while no item is
 * being edited. Single taps aren't held back for it: see [DoubleTapDetector].
 */
@Composable
fun PageScreen(
    onOpenSettings: () -> Unit,
    onOpenPageSettings: () -> Unit = onOpenSettings,
    /** Opens the Library tab; null when it is not available (no Books folder). */
    onOpenLibrary: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Goes up on every Home press; each one closes the Page's open dialogs and pickers. */
    homePresses: Int = 0,
    onSwipePastEdge: (PageTurn) -> Unit = {},
    onDoubleTap: () -> Unit = {},
    viewModel: PageViewModel = hiltViewModel(),
    appPicker: AppPickerViewModel = hiltViewModel(),
    widgetPicker: WidgetPickerViewModel = hiltViewModel(),
    appLists: AppListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
    }
    // Read so widgets redraw when apps are installed, removed or renamed.
    val installed by appLists.installed.collectAsStateWithLifecycle()

    // Where the widget picker was opened from, for a Launcher widget picked in it.
    var pickerCell by remember { mutableStateOf<GridPosition?>(null) }
    var menuCell by remember { mutableStateOf<GridPosition?>(null) }
    var optionsItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(homePresses) {
        if (homePresses > 0) {
            menuCell = null
            optionsItemId = null
            pickerCell = null
            widgetPicker.onDismiss()
        }
    }

    val actions = PageItemActions(
        installed = installed,
        launchEntry = appLists::onEntryTapped,
        openChosenApp = viewModel::onWidgetAppTapped,
        select = viewModel::onSelectItem,
        update = viewModel::onUpdateWidget,
        restack = viewModel::onRestackItem,
        setCard = viewModel::onSetItemCard,
        setSpacing = viewModel::onSetItemSpacing,
        carry = viewModel::onStartCarry,
        configureAction = { appWidgetId ->
            if (widgetPicker.canReconfigure(appWidgetId)) {
                { widgetPicker.onReconfigure(appWidgetId) }
            } else {
                null
            }
        },
        appPicker = appPicker,
    )

    val turnPage: (PageStep) -> Unit = remember(viewModel, onSwipePastEdge) {
        { step -> viewModel.onSwipe(step, onEdge = onSwipePastEdge) }
    }

    val viewConfiguration = LocalViewConfiguration.current
    val doubleTaps = remember(viewConfiguration) {
        DoubleTapDetector(viewConfiguration.doubleTapTimeoutMillis, viewConfiguration.touchSlop * 4)
    }
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val editing = state.selectedItemId != null
    val currentlyEditing by rememberUpdatedState(editing)
    // Grid taps arrive in the grid's coordinates, margin taps in the Page's: both are timed the same.
    val onEmptyTap: (Long, Offset) -> Unit = remember(doubleTaps) {
        { time, position ->
            if (!currentlyEditing && doubleTaps.onTap(time, position.x, position.y)) currentOnDoubleTap()
        }
    }

    // Volume keys turn one Page and stop at the first and last: no wrap, no edge-swipe target.
    VolumeKeyHandler { action ->
        val target = stepPage(state.pageIndex, state.pageCount, action)
        if (target != state.pageIndex) turnPage(if (target > state.pageIndex) PageStep.NEXT else PageStep.PREVIOUS)
    }

    // The Page is the bottom of the home app's back stack: Back only ends editing.
    BackHandler(enabled = true) { viewModel.onSelectItem(null) }

    val longPressSettings: () -> Unit = remember(viewModel, onOpenSettings) {
        { viewModel.onEditGesture(); onOpenSettings() }
    }

    val openSettings = stringResource(R.string.open_settings)
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { onLongClick(label = openSettings) { longPressSettings(); true } }
            .pointerInput(longPressSettings) {
                detectTapGestures(
                    onTap = { onEmptyTap(System.currentTimeMillis(), it) },
                    onLongPress = { longPressSettings() },
                )
            }
            .onHorizontalPageSwipe(turnPage),
    ) {
        val page = state.page
        SlidingPages(
            index = state.pageIndex,
            value = page,
            slide = LocalSlideBetweenPages.current,
            modifier = Modifier.fillMaxSize(),
        ) { shownPage ->
            PageGrid(
                items = shownPage?.items.orEmpty(),
                grid = state.grid,
                cellSizeDp = state.cellSizeDp,
                selectedItemId = state.selectedItemId,
                onGridMeasured = viewModel::onGridMeasured,
                onItemTap = { item ->
                    doubleTaps.reset()
                    actions.onItemTap(item, context)
                },
                onEmptyCellLongPress = {
                    viewModel.onEditGesture()
                    menuCell = it
                },
                onSelectItem = { itemId ->
                    if (itemId != null) viewModel.onEditGesture()
                    viewModel.onSelectItem(itemId)
                },
                onMoveItem = viewModel::onMoveItem,
                onResizeItem = viewModel::onResizeItem,
                onEmptyTap = onEmptyTap,
                // External spacing is padding inside the boxes at the screen edge, where the bezel hides them on e-ink devices.
                spacing = state.spacing,
            ) { item, heightPx ->
                PageItemContent(item, heightPx, editing, actions)
            }
        }

        state.carrying?.let { carry ->
            CarryBar(
                here = carry.pageId == state.page?.id,
                onPlace = viewModel::onPlaceCarried,
                onCancel = viewModel::onCancelCarry,
                modifier = Modifier.align(Alignment.BottomCenter).padding(KoSpacing.M),
            )
        }

        if (state.showGestureHint && !editing) {
            // Drawn over the grid but takes no touches, so every gesture it describes works through it.
            Text(
                stringResource(R.string.gesture_hint),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = KoSpacing.M, end = KoSpacing.M, bottom = KoSpacing.XL * 2),
            )
        }

        if (state.pageCount > 1 && !editing) {
            PageIndicator(
                count = state.pageCount,
                current = state.pageIndex,
                onStep = turnPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = KoSpacing.S),
            )
        }

        val selected = state.selectedItemId?.let { page?.item(it) }
        if (selected != null) {
            val barAlignment = state.grid?.let { editBarSide(selected, it.rows) }
                .let { if (it == EditBarSide.TOP) Alignment.TopCenter else Alignment.BottomCenter }
            KoEditBar(
                onOptions = { optionsItemId = selected.id },
                onRemove = { viewModel.onRemoveItem(selected.id) },
                onOpenSettings = {
                    viewModel.onSelectItem(null)
                    onOpenSettings()
                },
                onDone = { viewModel.onSelectItem(null) },
                modifier = Modifier.align(barAlignment).safeDrawingPadding().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
            )
        }
    }

    menuCell?.let { cell ->
        PageMenuDialog(
            onAddWidget = {
                menuCell = null
                pickerCell = cell
                widgetPicker.onOpen(cell)
            },
            onAddPage = {
                menuCell = null
                viewModel.onAddPage()
            },
            onOpenPageSettings = {
                menuCell = null
                onOpenPageSettings()
            },
            onOpenLibrary = onOpenLibrary?.let { open ->
                {
                    menuCell = null
                    open()
                }
            },
            onOpenSettings = {
                menuCell = null
                onOpenSettings()
            },
            onDismiss = { menuCell = null },
        )
    }

    val page = state.page
    val optionsItem = optionsItemId?.let { page?.item(it) }
    if (page != null && optionsItem != null) {
        PageItemOptions(optionsItem, page, globalSpacing = state.spacing, canMove = state.pageCount > 1, actions = actions, onDismiss = { optionsItemId = null })
    }

    HostedWidgetFlow(
        viewModel = widgetPicker,
        onPlace = viewModel::onAddHostedWidget,
        launcherKinds = LauncherWidgetKind.entries,
        onPickLauncher = { kind ->
            pickerCell?.let { viewModel.onAddLauncherWidget(kind.create(), it) }
            pickerCell = null
        },
    )
}

