package io.github.woxakv.koreaderlauncher.domain.page

import kotlin.math.abs

/** The id of the Page beside [pageId] in [step]'s direction, or null at either end of the list. */
fun PageLayout.neighbourPageId(pageId: String, step: PageStep): String? {
    val index = pages.indexOfFirst { it.id == pageId }
    if (index < 0) return null
    return pages.getOrNull(if (step == PageStep.NEXT) index + 1 else index - 1)?.id
}

/**
 * Which neighbouring Page an item dragged by [dragCells] cells sideways (negative is left) is being
 * pushed to: [PageStep.PREVIOUS] once it is a full cell past the grid's left edge, [PageStep.NEXT]
 * once it is a full cell past the right edge, else null. A full cell keeps a drag that merely
 * reaches the edge from counting.
 */
fun pageStepForDrag(col: Int, spanX: Int, columns: Int, dragCells: Float): PageStep? = when {
    -(col + dragCells) >= 1f -> PageStep.PREVIOUS
    col + spanX + dragCells - columns >= 1f -> PageStep.NEXT
    else -> null
}

/**
 * This layout with the item [itemId] taken off the Page [source] and put on its neighbour in [step]'s
 * direction, which becomes the current Page. It is the same item (same id, widget and so Hosted widget
 * id or Launcher widget settings, same size unless wider than the grid), drawn on top there.
 *
 * It lands in the row it came from, against the edge it came in by (right edge when going back,
 * left edge when going on), or at the free cell nearest that spot. Null when nothing can change: no
 * such item, no Page in that direction, or no room for it on that Page.
 */
fun PageLayout.movedToPage(source: PageTarget, itemId: String, step: PageStep): PageLayout? {
    val targetId = neighbourPageId(source.pageId, step) ?: return null
    val spec = source.grid ?: grid ?: FALLBACK_GRID
    val moved = page(source.pageId, spec)?.item(itemId) ?: return null
    val spanX = moved.spanX.coerceIn(1, spec.columns)
    val edgeCol = if (step == PageStep.NEXT) 0 else spec.columns - spanX
    return movedToPageId(source, itemId, targetId, GridPosition(edgeCol, moved.row))
}

/**
 * This layout with the item [itemId] taken off the Page [source] and put on the Page [targetId], which
 * becomes the current Page. It lands at the free cell nearest [preferred], or nearest where it was when
 * [preferred] is null. Null when nothing can change: no such item or Page, or no room on that Page.
 */
fun PageLayout.movedToPageId(source: PageTarget, itemId: String, targetId: String, preferred: GridPosition?): PageLayout? {
    if (targetId == source.pageId) return null
    val spec = source.grid ?: grid ?: FALLBACK_GRID
    val moved = page(source.pageId, spec)?.item(itemId) ?: return null
    val shownTarget = page(targetId, spec) ?: return null

    val spanX = moved.spanX.coerceIn(1, spec.columns)
    val spanY = moved.spanY.coerceIn(1, spec.rows)
    val position = nearestFreePosition(
        items = shownTarget.items,
        spanX = spanX,
        spanY = spanY,
        columnCount = spec.columns,
        rowCount = spec.rows,
        preferred = (preferred ?: GridPosition(moved.col, moved.row)).let {
            GridPosition(it.col.coerceIn(0, spec.columns - spanX), it.row.coerceIn(0, spec.rows - spanY))
        },
    ) ?: return null

    return edited(source) { page, _ -> page.copy(items = page.items.filterNot { it.id == itemId }) }
        .edited(PageTarget(targetId, spec)) { page, _ ->
            val top = (page.items.maxOfOrNull { it.zIndex } ?: -1) + 1
            page.copy(
                items = page.items + moved.copy(
                    col = position.col,
                    row = position.row,
                    spanX = spanX,
                    spanY = spanY,
                    zIndex = top,
                ),
            )
        }
        .withCurrentPage(targetId)
}

/**
 * Where a [spanX] x [spanY] footprint can go without overlapping [items]: the free position closest
 * to [preferred] (counted in cells, a row off counting double), earliest in row-major order among equals. Null when there is no
 * room anywhere.
 */
internal fun nearestFreePosition(
    items: List<PageItem>,
    spanX: Int,
    spanY: Int,
    columnCount: Int,
    rowCount: Int,
    preferred: GridPosition,
): GridPosition? {
    var best: GridPosition? = null
    var bestDistance = Int.MAX_VALUE
    for (row in 0..(rowCount - spanY)) {
        for (col in 0..(columnCount - spanX)) {
            if (items.any { it.overlaps(col, row, spanX, spanY) }) continue
            // A row off counts double: sliding along the row keeps the item where the user left it.
            val distance = abs(col - preferred.col) + 2 * abs(row - preferred.row)
            if (distance < bestDistance) {
                best = GridPosition(col, row)
                bestDistance = distance
            }
        }
    }
    return best
}

/** What [MoveItemToPageUseCase] did. */
enum class MoveToPageResult { MOVED, NO_ROOM }

/** Puts a carried item on another Page, at the free cell nearest [at] (or where it was), and turns to that Page. */
class MoveItemToPageUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(source: PageTarget, itemId: String, targetPageId: String, at: GridPosition? = null): MoveToPageResult {
        var result = MoveToPageResult.NO_ROOM
        repository.update { layout ->
            val moved = layout.movedToPageId(source, itemId, targetPageId, at)
            if (moved != null) result = MoveToPageResult.MOVED
            moved ?: layout
        }
        return result
    }
}
