package io.github.woxakv.koreaderlauncher.domain.page

/** The four ways an item's place in its Page's stacking order can be changed. */
enum class StackingAction { BRING_TO_FRONT, BRING_FORWARD, SEND_BACKWARD, SEND_TO_BACK }

/**
 * Applies [action] to the zIndex of the item with [targetId] within [items] (one Page's items).
 *
 * The order is global across the Page: sorting by zIndex ascending, ties in list order, is the paint
 * and touch order.
 * - **Bring to front** puts the item one above the highest other item.
 * - **Send to back** puts it one below the lowest other item.
 * - **Bring forward / send backward** swap zIndex with the neighbour one position away in that
 *   order, renumbering the Page to 0..n-1 first when the two tie.
 *
 * Returns the same list instance when nothing changes: the target isn't on the Page, it's alone, or
 * it's already at the requested extreme. Items keep their stored order either way.
 */
fun applyStacking(targetId: String, items: List<PageItem>, action: StackingAction): List<PageItem> {
    val target = items.firstOrNull { it.id == targetId } ?: return items
    val others = items.filter { it.id != targetId }
    if (others.isEmpty()) return items

    return when (action) {
        StackingAction.BRING_TO_FRONT -> {
            val highest = others.maxOf { it.zIndex }
            if (target.zIndex > highest) items else items.withZIndexes(mapOf(targetId to highest + 1))
        }
        StackingAction.SEND_TO_BACK -> {
            val lowest = others.minOf { it.zIndex }
            if (target.zIndex < lowest) items else items.withZIndexes(mapOf(targetId to lowest - 1))
        }
        StackingAction.BRING_FORWARD -> swapWithNeighbour(targetId, items, step = 1)
        StackingAction.SEND_BACKWARD -> swapWithNeighbour(targetId, items, step = -1)
    }
}

/**
 * Swaps the target with the item [step] positions away in paint order. `sortedBy` is stable, so ties
 * keep list order, which is the order they paint in. When the two tie, the Page is first renumbered
 * by rank: that changes what's stored without changing what's drawn.
 */
private fun swapWithNeighbour(targetId: String, items: List<PageItem>, step: Int): List<PageItem> {
    val order = items.sortedBy { it.zIndex }
    val index = order.indexOfFirst { it.id == targetId }
    val neighbourIndex = index + step
    if (neighbourIndex !in order.indices) return items

    val zIndexes = order.associate { it.id to it.zIndex }.toMutableMap()
    if (order[index].zIndex == order[neighbourIndex].zIndex) {
        order.forEachIndexed { rank, item -> zIndexes[item.id] = rank }
    }
    val neighbourId = order[neighbourIndex].id
    val targetZ = zIndexes.getValue(targetId)
    zIndexes[targetId] = zIndexes.getValue(neighbourId)
    zIndexes[neighbourId] = targetZ
    return items.withZIndexes(zIndexes)
}

private fun List<PageItem>.withZIndexes(zIndexes: Map<String, Int>): List<PageItem> =
    map { item -> zIndexes[item.id]?.let { item.copy(zIndex = it) } ?: item }
