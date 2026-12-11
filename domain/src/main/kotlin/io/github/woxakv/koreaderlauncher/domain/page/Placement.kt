package io.github.woxakv.koreaderlauncher.domain.page

/** A cell on the grid. */
data class GridPosition(val col: Int, val row: Int)

/**
 * Where a [spanX] x [spanY] footprint can go on a [columnCount] x [rowCount] grid without
 * overlapping any of [items]: [preferred] if it is free, otherwise the first free position in
 * row-major order. Null when there is no room anywhere.
 */
fun firstFreePosition(
    items: List<PageItem>,
    spanX: Int,
    spanY: Int,
    columnCount: Int,
    rowCount: Int,
    preferred: GridPosition? = null,
): GridPosition? {
    fun isFree(col: Int, row: Int): Boolean =
        col >= 0 && row >= 0 && spanX >= 1 && spanY >= 1 &&
            col + spanX <= columnCount && row + spanY <= rowCount &&
            items.none { it.overlaps(col, row, spanX, spanY) }

    if (preferred != null && isFree(preferred.col, preferred.row)) return preferred
    for (row in 0..(rowCount - spanY)) {
        for (col in 0..(columnCount - spanX)) {
            if (isFree(col, row)) return GridPosition(col, row)
        }
    }
    return null
}
