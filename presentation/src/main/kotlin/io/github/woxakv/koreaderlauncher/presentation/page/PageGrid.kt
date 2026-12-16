package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.pageStepForDrag
import io.github.woxakv.koreaderlauncher.domain.page.TapPoint
import io.github.woxakv.koreaderlauncher.domain.page.coversCell
import io.github.woxakv.koreaderlauncher.domain.page.cycleSelection
import io.github.woxakv.koreaderlauncher.domain.page.gridBounds
import kotlin.math.roundToInt

/**
 * The Page's grid: as many whole cells of the user's cell size as fit, centred sideways and pinned to the top (the
 * leftover height, under one cell, goes below the grid, not above it), with every item
 * drawn in paint order (ascending zIndex).
 *
 * Gestures on the grid area (margins around it are left to the Page itself):
 * - Tap: opens the top item under the finger. While editing, selects instead, and tapping the same
 *   spot again walks down a stack of overlapping items; tapping empty space ends editing.
 * - Tap on empty space, when not editing: [onEmptyTap], with the tap's time and position.
 * - Long-press: starts editing the top item under the finger, or on an empty cell, [onEmptyCellLongPress].
 * - While editing, the selected item is dragged to move it and its corner handle dragged to resize it.
 *   To another Page it is carried instead (see PageViewModel.onStartCarry).
 *
 * Only taps and long-presses are detected here, and only the selected item consumes drags, so an
 * upward swipe that starts on empty space still reaches the Page.
 */
@Composable
fun PageGrid(
    items: List<PageItem>,
    grid: GridSpec?,
    cellSizeDp: Int,
    selectedItemId: String?,
    onGridMeasured: (columns: Int, rows: Int, cellSizeDp: Int) -> Unit,
    onItemTap: (PageItem) -> Unit,
    onEmptyCellLongPress: (GridPosition) -> Unit,
    onSelectItem: (String?) -> Unit,
    onMoveItem: (itemId: String, col: Int, row: Int) -> Unit,
    onResizeItem: (itemId: String, spanX: Int, spanY: Int) -> Unit,
    modifier: Modifier = Modifier,
    onEmptyTap: (timeMillis: Long, position: Offset) -> Unit = { _, _ -> },
    itemContent: @Composable (item: PageItem, heightPx: Int) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = (maxWidth / cellSizeDp.dp).toInt()
        val rows = (maxHeight / cellSizeDp.dp).toInt()
        LaunchedEffect(columns, rows, cellSizeDp) { onGridMeasured(columns, rows, cellSizeDp) }

        // Until the view model has the grid on screen, items are laid out for another grid.
        if (grid != GridSpec(columns, rows, cellSizeDp)) return@BoxWithConstraints

        val density = LocalDensity.current
        val cellPx = with(density) { cellSizeDp.dp.roundToPx() }
        val editing = selectedItemId != null
        val currentItems by rememberUpdatedState(items)
        val tapItem by rememberUpdatedState(onItemTap)
        val longPressEmptyCell by rememberUpdatedState(onEmptyCellLongPress)
        val selectItem by rememberUpdatedState(onSelectItem)
        val tapEmpty by rememberUpdatedState(onEmptyTap)
        val gridLineColor = MaterialTheme.colorScheme.outlineVariant
        var lastTap by remember { mutableStateOf<TapPoint?>(null) }
        var cycleIndex by remember { mutableIntStateOf(0) }

        Box(
            modifier = Modifier
                .size(with(density) { (columns * cellPx).toDp() }, with(density) { (rows * cellPx).toDp() })
                .then(if (editing) Modifier.drawBehind { drawGridLines(columns, rows, cellPx, gridLineColor) } else Modifier)
                .pointerInput(cellPx, columns, rows, editing) {
                    fun cellAt(offset: Offset) = GridPosition(
                        (offset.x / cellPx).toInt().coerceIn(0, columns - 1),
                        (offset.y / cellPx).toInt().coerceIn(0, rows - 1),
                    )
                    fun itemsAt(cell: GridPosition) = currentItems.filter { it.coversCell(cell.col, cell.row) }

                    detectTapGestures(
                        onTap = { offset ->
                            val under = itemsAt(cellAt(offset))
                            if (editing) {
                                val tap = TapPoint(offset.x.roundToInt(), offset.y.roundToInt())
                                val result = cycleSelection(under, tap, lastTap, cycleIndex, viewConfiguration.touchSlop.roundToInt())
                                lastTap = tap
                                cycleIndex = result.index
                                selectItem(result.selected?.id)
                            } else {
                                val top = under.topmost()
                                if (top != null) tapItem(top) else tapEmpty(System.currentTimeMillis(), offset)
                            }
                        },
                        onLongPress = { offset ->
                            val cell = cellAt(offset)
                            val top = itemsAt(cell).topmost()
                            lastTap = null
                            if (top != null) selectItem(top.id) else longPressEmptyCell(cell)
                        },
                    )
                },
        ) {
            items.sortedBy { it.zIndex }.forEach { item ->
                key(item.id) {
                    GridItemBox(
                        item = item,
                        cellPx = cellPx,
                        columns = columns,
                        rows = rows,
                        selected = item.id == selectedItemId,
                        editing = editing,
                        onMove = { col, row -> onMoveItem(item.id, col, row) },
                        onResize = { spanX, spanY -> onResizeItem(item.id, spanX, spanY) },
                        content = itemContent,
                    )
                }
            }
        }
    }
}

/** The item drawn last, which is the one on top: highest zIndex, ties to the later stored item. */
private fun List<PageItem>.topmost(): PageItem? = sortedBy { it.zIndex }.lastOrNull()

@Composable
private fun GridItemBox(
    item: PageItem,
    cellPx: Int,
    columns: Int,
    rows: Int,
    selected: Boolean,
    editing: Boolean,
    onMove: (col: Int, row: Int) -> Unit,
    onResize: (spanX: Int, spanY: Int) -> Unit,
    content: @Composable (item: PageItem, heightPx: Int) -> Unit,
) {
    val resizeDescription = stringResource(R.string.resize)
    val density = LocalDensity.current
    val current by rememberUpdatedState(item)
    val move by rememberUpdatedState(onMove)
    val resize by rememberUpdatedState(onResize)
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var resizeX by remember { mutableFloatStateOf(0f) }
    var resizeY by remember { mutableFloatStateOf(0f) }

    fun cells(px: Float) = (px / cellPx).roundToInt()
    val spanX = (item.spanX + cells(resizeX)).coerceIn(1, columns - item.col)
    val spanY = (item.spanY + cells(resizeY)).coerceIn(1, rows - item.row)
    val col = (item.col + cells(dragX)).coerceIn(0, columns - spanX)
    val row = (item.row + cells(dragY)).coerceIn(0, rows - spanY)
    val bounds = gridBounds(col, row, spanX, spanY, cellPx)
    val outline = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = Modifier
            .offset { IntOffset(bounds.left, bounds.top) }
            .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
            .then(
                when {
                    selected -> Modifier.border(2.dp, outline)
                    editing -> Modifier.border(1.dp, outline.copy(alpha = 0.3f))
                    else -> Modifier
                },
            )
            .then(
                if (!selected) {
                    Modifier
                } else {
                    Modifier.pointerInput(item.id, cellPx, columns, rows) {
                        detectDragGestures(
                            onDragEnd = {
                                val it = current
                                val toCol = (it.col + cells(dragX)).coerceIn(0, columns - it.spanX)
                                val toRow = (it.row + cells(dragY)).coerceIn(0, rows - it.spanY)
                                dragX = 0f
                                dragY = 0f
                                if (toCol != it.col || toRow != it.row) {
                                    move(toCol, toRow)
                                }
                            },
                            onDragCancel = { dragX = 0f; dragY = 0f },
                        ) { change, amount ->
                            change.consume()
                            dragX += amount.x
                            dragY += amount.y
                        }
                    }
                },
            ),
    ) {
        content(item, bounds.height)

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(RESIZE_HANDLE_SIZE)
                    .background(outline)
                    .semantics { contentDescription = resizeDescription }
                    .pointerInput(item.id, cellPx, columns, rows) {
                        detectDragGestures(
                            onDragEnd = {
                                val it = current
                                val toSpanX = (it.spanX + cells(resizeX)).coerceIn(1, columns - it.col)
                                val toSpanY = (it.spanY + cells(resizeY)).coerceIn(1, rows - it.row)
                                resizeX = 0f
                                resizeY = 0f
                                if (toSpanX != it.spanX || toSpanY != it.spanY) resize(toSpanX, toSpanY)
                            },
                            onDragCancel = { resizeX = 0f; resizeY = 0f },
                        ) { change, amount ->
                            change.consume()
                            resizeX += amount.x
                            resizeY += amount.y
                        }
                    },
            )
        }
    }
}

private val RESIZE_HANDLE_SIZE = 20.dp

private fun DrawScope.drawGridLines(
    columns: Int,
    rows: Int,
    cellPx: Int,
    color: Color,
) {
    for (c in 0..columns) {
        val x = (c * cellPx).toFloat()
        drawLine(color, Offset(x, 0f), Offset(x, size.height))
    }
    for (r in 0..rows) {
        val y = (r * cellPx).toFloat()
        drawLine(color, Offset(0f, y), Offset(size.width, y))
    }
}
