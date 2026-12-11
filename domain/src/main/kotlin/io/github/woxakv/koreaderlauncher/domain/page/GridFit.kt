package io.github.woxakv.koreaderlauncher.domain.page

/**
 * Whether [item] may occupy the footprint ([col], [row]) x ([spanX], [spanY]) on a
 * [columnCount] x [rowCount] grid already holding [items].
 *
 * - **On the grid**, always: no negative origin, no span below one, no edge past the last cell.
 * - **Clear of every other item**, unless [allowOverlap]. Overlap is a legal layout, but only when
 *   the user asks for it by dragging one item onto another; automatic placement leaves this false.
 *
 * [item] is excluded from the overlap test by [PageItem.id], so a move or resize is checked against
 * the rest of the Page, not against where the item currently is.
 */
fun fitsOnGrid(
    item: PageItem,
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int,
    items: List<PageItem>,
    columnCount: Int,
    rowCount: Int,
    allowOverlap: Boolean = false,
): Boolean {
    if (col < 0 || row < 0 || spanX < 1 || spanY < 1) return false
    if (col + spanX > columnCount || row + spanY > rowCount) return false
    if (allowOverlap) return true
    return items.none { other -> other.id != item.id && other.overlaps(col, row, spanX, spanY) }
}

/** [desiredSpanY], reduced only as far as the bottom edge of the grid forces, and never below one. */
fun clampSpanYToGrid(target: PageItem, desiredSpanY: Int, rowCount: Int): Int =
    desiredSpanY.coerceIn(1, (rowCount - target.row).coerceAtLeast(1))

/** [desiredSpanX], reduced only as far as the right edge of the grid forces, and never below one. */
fun clampSpanXToGrid(target: PageItem, desiredSpanX: Int, columnCount: Int): Int =
    desiredSpanX.coerceIn(1, (columnCount - target.col).coerceAtLeast(1))
