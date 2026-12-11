package io.github.woxakv.koreaderlauncher.domain.page

/** Which edge of the Page the edit bar sits on. */
enum class EditBarSide { TOP, BOTTOM }

/**
 * The edit bar sits at the top when the selected item's last row is in the lower half of the grid,
 * otherwise at the bottom. Going by the item's lower edge keeps the bar off its resize handle, which
 * sits there. The middle row of an odd grid counts as the upper half.
 */
fun editBarSide(item: PageItem, rows: Int): EditBarSide {
    val lastRowCentre = item.row + item.spanY - 0.5
    return if (lastRowCentre > rows / 2.0) EditBarSide.TOP else EditBarSide.BOTTOM
}
