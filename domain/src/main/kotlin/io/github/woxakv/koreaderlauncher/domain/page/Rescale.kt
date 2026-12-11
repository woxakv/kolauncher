package io.github.woxakv.koreaderlauncher.domain.page

import kotlin.math.roundToInt

/** The grid a Page is shown on: how many whole cells fit, and how big each one is. */
data class GridSpec(val columns: Int, val rows: Int, val cellSizeDp: Int)

/**
 * Restates this item's position and span on a grid whose cell size changed from [oldCellSizeDp] to
 * [newCellSizeDp], keeping (as closely as whole cells allow) the same physical place on screen, then
 * clamps it inside a [columnCount] x [rowCount] grid.
 *
 * Counts scale by `old / new`: a smaller cell means more of them for the same pixels. Best effort:
 * rounding can push two neighbours one cell into each other, which [Page.rescaleForCellSize]
 * resolves.
 */
fun PageItem.rescaleForCellSize(
    oldCellSizeDp: Int,
    newCellSizeDp: Int,
    columnCount: Int,
    rowCount: Int,
): PageItem {
    if (oldCellSizeDp <= 0 || newCellSizeDp <= 0 || columnCount <= 0 || rowCount <= 0) return this
    val ratio = oldCellSizeDp.toDouble() / newCellSizeDp.toDouble()

    // Spans first: the position clamp depends on them.
    val spanX = (spanX * ratio).roundToInt().coerceIn(1, columnCount)
    val spanY = (spanY * ratio).roundToInt().coerceIn(1, rowCount)
    val col = (col * ratio).roundToInt().coerceIn(0, columnCount - spanX)
    val row = (row * ratio).roundToInt().coerceIn(0, rowCount - spanY)
    return copy(col = col, row = row, spanX = spanX, spanY = spanY)
}

/**
 * [PageItem.rescaleForCellSize] for every item, then resolves only the collisions the rescale
 * itself introduced.
 *
 * Every pair of items that already overlapped is recorded first; a pair that overlaps afterwards is
 * accidental only if it is not in that set. The later item of an accidental pair moves to
 * [firstFreePosition] (or stays put if the Page is full). Keying on pairs lets an item keep an
 * intentional overlap with one neighbour while being moved off a new one.
 */
fun Page.rescaleForCellSize(
    oldCellSizeDp: Int,
    newCellSizeDp: Int,
    columnCount: Int,
    rowCount: Int,
): Page {
    val originals = items
    val intentionalOverlaps = buildSet {
        for (i in originals.indices) {
            for (j in i + 1 until originals.size) {
                if (originals[i].overlaps(originals[j])) add(i to j)
            }
        }
    }

    val placed = mutableListOf<PageItem>()
    originals.forEachIndexed { index, original ->
        val rescaled = original.rescaleForCellSize(oldCellSizeDp, newCellSizeDp, columnCount, rowCount)
        val hasAccidentalOverlap = placed.indices.any { earlier ->
            (earlier to index) !in intentionalOverlaps && placed[earlier].overlaps(rescaled)
        }
        val resolved = if (hasAccidentalOverlap) {
            firstFreePosition(placed, rescaled.spanX, rescaled.spanY, columnCount, rowCount)
                ?.let { rescaled.copy(col = it.col, row = it.row) }
                ?: rescaled
        } else {
            rescaled
        }
        placed.add(resolved)
    }
    return copy(items = placed)
}

/** [Page.rescaleForCellSize] for every Page. */
fun List<Page>.rescaleForCellSize(
    oldCellSizeDp: Int,
    newCellSizeDp: Int,
    columnCount: Int,
    rowCount: Int,
): List<Page> = map { it.rescaleForCellSize(oldCellSizeDp, newCellSizeDp, columnCount, rowCount) }

/**
 * This Page, laid out for [from], restated for [to]: a cell-size change rescales by the size ratio,
 * and a rotation (same cell size, different column and row counts) clamps items inside the new grid.
 * Either way, collisions the change introduced are resolved and intentional overlaps kept.
 */
fun Page.rescaleForGrid(from: GridSpec, to: GridSpec): Page =
    if (from == to) this else rescaleForCellSize(from.cellSizeDp, to.cellSizeDp, to.columns, to.rows)
