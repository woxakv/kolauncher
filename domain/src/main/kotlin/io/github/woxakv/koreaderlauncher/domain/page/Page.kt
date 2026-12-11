package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition

/**
 * One home screen: a grid of [PageItem]s the user places, moves and resizes.
 *
 * Pages are stored as a list ([PageLayout.pages]) so more than one can exist; [id] is stable across
 * reorders and renames.
 */
data class Page(
    val id: String,
    val name: String,
    val items: List<PageItem> = emptyList(),
)

/**
 * One widget placed on a [Page], with its footprint on the grid.
 *
 * [col]/[row]/[spanX]/[spanY] are whole cells. [zIndex] is the paint and touch order within this
 * Page only: items are drawn in ascending zIndex, ties broken by list order, so the last one drawn
 * is on top. Values need not be contiguous and may be negative.
 *
 * [id] is stable for the item's lifetime, so an edit (a move, a picker result) can find its target
 * even when items are stacked or have moved since.
 */
data class PageItem(
    val id: String,
    val col: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int,
    val zIndex: Int = 0,
    val widget: PageWidget,
    /** Whether the item is drawn as a card: the design tokens' outline, corners and Card fill, if one is set. */
    val card: Boolean = false,
)

/**
 * What a [PageItem] shows: a [LauncherWidget], drawn by the launcher itself, or a Hosted widget
 * supplied by another app (added with Hosted widget support).
 */
sealed interface PageWidget

/** A widget the launcher draws itself; it exists only inside this launcher. */
sealed interface LauncherWidget : PageWidget {

    /**
     * The time, with the date under it in a smaller font when [showDate] is on. Tapping anywhere on it
     * opens [app], or the system's alarm screen when [app] is null.
     */
    data class Clock(
        val alignment: HorizontalAlignment = HorizontalAlignment.START,
        val app: AppId? = null,
        val showDate: Boolean = false,
    ) : LauncherWidget

    /**
     * 1–8 apps shown as text, one per [AppSlot], laid out in [direction]. [alignment] places each
     * entry across the list: start/centre/end of its row when vertical, top/centre/bottom of its
     * column when horizontal. See AppList.kt for the operations on it.
     */
    data class AppList(
        val slots: List<AppSlot> = List(DEFAULT_APP_LIST_SLOT_COUNT) { AppSlot() },
        val direction: ListDirection = ListDirection.VERTICAL,
        val alignment: HorizontalAlignment = HorizontalAlignment.START,
        val icons: IconPosition = IconPosition.OFF,
    ) : LauncherWidget
}

/** Where content sits across the width of its item. */
enum class HorizontalAlignment { START, CENTER, END }

/** Where content sits down the height of its screen. */
enum class VerticalAlignment { TOP, MIDDLE, BOTTOM }

/** Which way a list-shaped Launcher widget lays out its entries. */
enum class ListDirection { VERTICAL, HORIZONTAL }

/** The item with [itemId], or null if it is not on this Page. */
fun Page.item(itemId: String): PageItem? = items.firstOrNull { it.id == itemId }

/** The widget of the item [itemId] if it is a [T], else null. */
inline fun <reified T : PageWidget> Page.widget(itemId: String): T? = item(itemId)?.widget as? T

/** Whether this item's footprint intersects the [spanX] x [spanY] footprint at ([col], [row]). */
fun PageItem.overlaps(col: Int, row: Int, spanX: Int, spanY: Int): Boolean =
    col < this.col + this.spanX && this.col < col + spanX &&
        row < this.row + this.spanY && this.row < row + spanY

/** Whether this item's footprint intersects [other]'s. */
fun PageItem.overlaps(other: PageItem): Boolean = overlaps(other.col, other.row, other.spanX, other.spanY)

/** Whether this item's footprint contains the single cell ([col], [row]). */
fun PageItem.coversCell(col: Int, row: Int): Boolean = overlaps(col, row, 1, 1)
