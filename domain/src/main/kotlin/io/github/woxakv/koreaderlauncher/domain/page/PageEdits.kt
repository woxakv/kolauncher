package io.github.woxakv.koreaderlauncher.domain.page

/**
 * Where an edit to a Page's content happens: the Page, and the [grid] it is shown on. A null grid
 * (nothing measured yet, such as an add from Settings) means the grid the layout was last stored
 * with, or [FALLBACK_GRID] on a fresh install.
 */
data class PageTarget(val pageId: String, val grid: GridSpec?) {
    fun item(itemId: String) = ItemTarget(this, itemId)
}

/** One item on a Page, addressed by its stable id, as the Page is shown on [page]'s grid. */
data class ItemTarget(val page: PageTarget, val itemId: String)

/** Assumed until the Page has been measured once: a small phone in portrait. */
val FALLBACK_GRID = GridSpec(columns = 6, rows = 10, cellSizeDp = GridSettings.DEFAULT_CELL_SIZE_DP)

/**
 * This layout with [transform] applied to the Page [PageTarget.pageId] as the user sees it on the
 * target grid, stored with that grid.
 *
 * - **Same cell size** (a rotation, or a smaller window): stored positions are already in this
 *   grid's units, so only what the edit changed is rewritten. Items the edit didn't move or resize
 *   keep their stored place, even where the smaller grid shows them squeezed; other Pages are left
 *   alone. Rotating back restores them.
 * - **New cell size**: every Page is restated for the new grid first (see [Page.rescaleForGrid]),
 *   because stored positions are counted in cells of the old size.
 */
fun PageLayout.edited(target: PageTarget, transform: (Page, GridSpec) -> Page): PageLayout {
    val spec = target.grid ?: grid ?: FALLBACK_GRID
    val from = grid
    if (from != null && from.cellSizeDp != spec.cellSizeDp) {
        return copy(
            pages = pages.map { page ->
                val shown = page.rescaleForGrid(from, spec)
                if (page.id == target.pageId) transform(shown, spec) else shown
            },
            grid = spec,
        )
    }
    return copy(
        pages = pages.map { page ->
            if (page.id != target.pageId) return@map page
            val shown = if (from == null) page else page.rescaleForGrid(from, spec)
            page.keepingUnmovedItems(shown, transform(shown, spec))
        },
        grid = spec,
    )
}

/**
 * [edited]'s items, except that an item whose footprint the edit left as [shown] keeps the footprint
 * stored in this Page: the edit may have changed its widget or stacking, but not where it is.
 */
private fun Page.keepingUnmovedItems(shown: Page, edited: Page): Page {
    val stored = items.associateBy { it.id }
    val before = shown.items.associateBy { it.id }
    return edited.copy(
        items = edited.items.map { item ->
            val original = stored[item.id] ?: return@map item
            val wasShown = before[item.id] ?: return@map item
            if (item.sameFootprint(wasShown)) {
                item.copy(col = original.col, row = original.row, spanX = original.spanX, spanY = original.spanY)
            } else {
                item
            }
        },
    )
}

private fun PageItem.sameFootprint(other: PageItem) =
    col == other.col && row == other.row && spanX == other.spanX && spanY == other.spanY

/** Stores [PageLayout.edited]: the single path every change to a Page's content goes through. */
internal suspend fun PageLayoutRepository.editPage(target: PageTarget, transform: (Page, GridSpec) -> Page) =
    update { it.edited(target, transform) }

/** [editPage] for one item; the rest of the Page is passed along for checks such as overlap. */
internal suspend fun PageLayoutRepository.editItem(
    target: ItemTarget,
    transform: (item: PageItem, page: Page, grid: GridSpec) -> PageItem,
) = editPage(target.page) { page, spec ->
    page.copy(items = page.items.map { if (it.id == target.itemId) transform(it, page, spec) else it })
}

/**
 * Adds [widget] as a new item with id [id] at [at] if it fits there, else at the first free cell,
 * with the footprint [footprint] picks for the grid (clamped to it), drawn above everything else.
 * Returns false, storing nothing new, when the Page has no room.
 */
internal suspend fun PageLayoutRepository.placeNewItem(
    target: PageTarget,
    id: String,
    widget: PageWidget,
    at: GridPosition?,
    footprint: (GridSpec) -> Footprint,
): Boolean {
    var added = false
    editPage(target) { page, spec ->
        val size = footprint(spec)
        val spanX = size.spanX.coerceIn(1, spec.columns)
        val spanY = size.spanY.coerceIn(1, spec.rows)
        val position = firstFreePosition(page.items, spanX, spanY, spec.columns, spec.rows, at)
            ?: return@editPage page
        added = true
        page.copy(
            items = page.items + PageItem(
                id = id,
                col = position.col,
                row = position.row,
                spanX = spanX,
                spanY = spanY,
                zIndex = (page.items.maxOfOrNull { it.zIndex } ?: -1) + 1,
                widget = widget,
            ),
        )
    }
    return added
}

/** Frees every Hosted widget id [widgets] hold: the one way ids go back when items or Pages go. */
internal suspend fun HostedWidgetIdReleaser.releaseHeldBy(widgets: List<PageWidget>) {
    val ids = widgets.flatMap { it.hostedWidgetIds() }
    if (ids.isNotEmpty()) release(ids)
}
