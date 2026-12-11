package io.github.woxakv.koreaderlauncher.domain.page

import kotlin.math.hypot

/** A touch position in the grid's own pixel coordinates. */
data class TapPoint(val x: Int, val y: Int)

/** Which position in the stack under a tap is now selected, and the item there (null if none). */
data class TapCycleResult(val index: Int, val selected: PageItem?)

/**
 * Resolves which of several overlapping items a tap selects, cycling down the stack when the user
 * taps the same spot again: only the topmost item can receive a touch, so tapping the same place
 * twice has to mean "not that one, the next one down".
 *
 * - A tap at a **new** place (further than [touchSlopPx] from the last one) selects the top item.
 * - A tap at the **same** place moves one step down, wrapping back to the top.
 *
 * [candidates] are the items under the tap, in stored order. The stack is
 * `sortedBy { zIndex }.reversed()`, not `sortedByDescending`, so that on a zIndex tie the later
 * stored item, which paints on top, comes first. [previousCycleIndex] is advisory and wrapped into
 * range, because the Page can change between two taps.
 */
fun cycleSelection(
    candidates: List<PageItem>,
    tapPoint: TapPoint,
    previousTapPoint: TapPoint?,
    previousCycleIndex: Int,
    touchSlopPx: Int,
): TapCycleResult {
    val stack = candidates.sortedBy { it.zIndex }.reversed()
    if (stack.isEmpty()) return TapCycleResult(index = 0, selected = null)
    val sameSpot = previousTapPoint != null && tapPoint.isWithin(touchSlopPx, previousTapPoint)
    val index = if (sameSpot) Math.floorMod(previousCycleIndex + 1, stack.size) else 0
    return TapCycleResult(index = index, selected = stack[index])
}

/** Whether this point is close enough to [other] to count as the same spot on screen. */
fun TapPoint.isWithin(slopPx: Int, other: TapPoint): Boolean =
    hypot((x - other.x).toFloat(), (y - other.y).toFloat()) <= slopPx
