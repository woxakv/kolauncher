package io.github.woxakv.koreaderlauncher.domain.page

/** A grid footprint in pixels, relative to the top-left corner of the grid's container. */
data class GridBounds(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * Pixel bounds of the footprint ([col], [row]) x ([spanX], [spanY]) on cells of [cellSizePx],
 * shifted by the grid's own origin ([offsetX], [offsetY]).
 *
 * The single definition of that arithmetic: items, the edit selection and the drag preview are all
 * placed from it, so they can never disagree about where a cell range is.
 */
fun gridBounds(
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int,
    cellSizePx: Int,
    offsetX: Int = 0,
    offsetY: Int = 0,
): GridBounds = GridBounds(
    left = offsetX + col * cellSizePx,
    top = offsetY + row * cellSizePx,
    width = spanX * cellSizePx,
    height = spanY * cellSizePx,
)

/** [gridBounds] for this item's own position and span. */
fun PageItem.gridBounds(cellSizePx: Int, offsetX: Int = 0, offsetY: Int = 0): GridBounds =
    gridBounds(col, row, spanX, spanY, cellSizePx, offsetX, offsetY)
