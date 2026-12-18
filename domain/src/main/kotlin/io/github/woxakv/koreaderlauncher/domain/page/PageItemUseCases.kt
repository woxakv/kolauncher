package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_EXTERNAL_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_GAP_KEY
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_SPACING_FOLLOWS_GLOBAL
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore

/*
 * One use case per change to what is on a Page. Each takes a PageTarget or ItemTarget, and the Page
 * is edited as it is shown on that grid: see PageLayout.edited.
 */

/** Adds a Launcher widget to a Page. */
class AddLauncherWidgetUseCase(
    private val repository: PageLayoutRepository,
    private val ids: ItemIdGenerator,
) {
    /**
     * Adds [widget] at [at] if it fits there, else at the first free cell, at its default size
     * ([defaultFootprint]). Returns its id, or null when the Page has no room for it.
     */
    suspend operator fun invoke(target: PageTarget, widget: LauncherWidget, at: GridPosition? = null): String? {
        val id = ids.newId()
        val added = repository.placeNewItem(target, id, widget, at) { widget.defaultFootprint(it) }
        return id.takeIf { added }
    }
}

/**
 * Places a bound Hosted widget on a Page. The item owns the widget's id from then on; when it can't
 * be placed, the id is freed.
 */
class AddHostedWidgetUseCase(
    private val repository: PageLayoutRepository,
    private val hostedWidgetIds: HostedWidgetIdReleaser,
    private val ids: ItemIdGenerator,
) {
    /**
     * Places [widget] at [at] if it fits there, else at the first free cell, sized to cover its
     * minimum size (clamped to the grid). Returns its id, or null when the Page has no room.
     */
    suspend operator fun invoke(
        target: PageTarget,
        widget: HostedWidget,
        minWidthDp: Int,
        minHeightDp: Int,
        at: GridPosition? = null,
    ): String? {
        val id = ids.newId()
        val added = repository.placeNewItem(target, id, widget, at) { spec ->
            Footprint(spanForMinDimension(minWidthDp, spec.cellSizeDp), spanForMinDimension(minHeightDp, spec.cellSizeDp))
        }
        if (!added) hostedWidgetIds.releaseHeldBy(listOf(widget))
        return id.takeIf { added }
    }
}

/** Moves an item. Landing on another item is allowed; leaving the grid is not. */
class MoveItemUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(target: ItemTarget, col: Int, row: Int) =
        repository.editItem(target) { item, page, spec ->
            val fits = fitsOnGrid(item, col, row, item.spanX, item.spanY, page.items, spec.columns, spec.rows, allowOverlap = true)
            if (fits) item.copy(col = col, row = row) else item
        }
}

/** Resizes an item, clamped to the grid edge and at least one cell each way. */
class ResizeItemUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(target: ItemTarget, spanX: Int, spanY: Int) =
        repository.editItem(target) { item, _, spec ->
            item.copy(
                spanX = clampSpanXToGrid(item, spanX, spec.columns),
                spanY = clampSpanYToGrid(item, spanY, spec.rows),
            )
        }
}

/**
 * Takes an item off its Page. A Hosted widget's id is freed with it, the same way as when a whole
 * Page goes (see RemovePageUseCase). Always remove items through here.
 */
class RemoveItemUseCase(
    private val repository: PageLayoutRepository,
    private val hostedWidgetIds: HostedWidgetIdReleaser,
) {
    suspend operator fun invoke(target: ItemTarget) {
        var removed: PageItem? = null
        repository.editPage(target.page) { page, _ ->
            removed = page.item(target.itemId)
            page.copy(items = page.items.filterNot { it.id == target.itemId })
        }
        removed?.let { hostedWidgetIds.releaseHeldBy(listOf(it.widget)) }
    }
}

/** Changes where an item sits in its Page's stacking order. */
class RestackItemUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(target: ItemTarget, action: StackingAction) =
        repository.editPage(target.page) { page, _ -> page.copy(items = applyStacking(target.itemId, page.items, action)) }
}

/**
 * Changes a Launcher widget's own settings, then re-fits it if its type asks for that (see
 * [refittedAfterChange]). Hosted widgets are left alone. [update] changes one widget type only.
 */
/** Turns the card look of one item on or off; it applies to every kind of widget. */
class SetItemCardUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(target: ItemTarget, card: Boolean) =
        repository.editItem(target) { item, _, _ -> if (item.card == card) item else item.copy(card = card) }
}

/**
 * Sets the spacing one item has of its own; a null value goes back to following the global one. This app's
 * own widgets draw themselves, so they are also handed the values in their settings.
 */
class SetItemSpacingUseCase(
    private val repository: PageLayoutRepository,
    private val widgetSettings: WidgetSettingsStore,
) {
    suspend operator fun invoke(target: ItemTarget, spacing: WidgetSpacing) {
        val own = WidgetSpacing.of(spacing.externalDp, spacing.gapDp)
        var hosted: HostedWidget? = null
        repository.editItem(target) { item, _, _ ->
            hosted = item.widget as? HostedWidget
            if (item.spacing == own) item else item.copy(spacing = own)
        }
        hosted?.let {
            widgetSettings.write(
                it,
                mapOf(
                    WIDGET_EXTERNAL_KEY to (own.externalDp ?: WIDGET_SPACING_FOLLOWS_GLOBAL),
                    WIDGET_GAP_KEY to (own.gapDp ?: WIDGET_SPACING_FOLLOWS_GLOBAL),
                ),
            )
        }
    }
}

class UpdateLauncherWidgetUseCase(private val repository: PageLayoutRepository) {
    suspend operator fun invoke(target: ItemTarget, transform: (LauncherWidget) -> LauncherWidget) =
        repository.editItem(target) { item, _, spec ->
            val before = item.widget as? LauncherWidget ?: return@editItem item
            val after = transform(before)
            if (after == before) item else item.copy(widget = after).refittedAfterChange(before, spec)
        }

    /** Changes the widget at [target] if it is a [T]; any other widget is left alone. */
    suspend inline fun <reified T : LauncherWidget> update(target: ItemTarget, crossinline transform: (T) -> T) =
        invoke(target) { widget -> if (widget is T) transform(widget) else widget }
}
