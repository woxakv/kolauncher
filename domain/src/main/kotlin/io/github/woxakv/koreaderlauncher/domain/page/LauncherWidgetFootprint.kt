package io.github.woxakv.koreaderlauncher.domain.page

/*
 * How big each Launcher widget type is made. A new LauncherWidget type adds its branch to the two
 * `when`s below (the compiler insists), and is then added, sized and re-fitted like the others.
 */

/** A size in whole cells. */
data class Footprint(val spanX: Int, val spanY: Int)

/** Widest a newly placed Launcher widget is made, so it doesn't stretch across a tablet. */
const val MAX_DEFAULT_SPAN_X = 8

/** The clock's large digits need about two 48 dp rows. */
const val DEFAULT_CLOCK_SPAN_Y = 2


fun defaultClockSpanX(columns: Int): Int = columns.coerceIn(1, MAX_DEFAULT_SPAN_X)

/** The footprint a newly added Launcher widget gets on [grid], before clamping to it. */
fun LauncherWidget.defaultFootprint(grid: GridSpec): Footprint = when (this) {
    is LauncherWidget.Clock -> Footprint(defaultClockSpanX(grid.columns), DEFAULT_CLOCK_SPAN_Y)
    is LauncherWidget.AppList -> when (direction) {
        ListDirection.VERTICAL -> Footprint(defaultAppListSpanX(grid.columns), defaultAppListSpanY(slots.size))
        ListDirection.HORIZONTAL -> Footprint(defaultAppListSpanXForSlots(slots.size), defaultAppListSpanYForGrid(grid.rows))
    }
}

/**
 * This item after its Launcher widget changed from [before]. Most keep the size the user gave them;
 * an App List whose slot count or direction changed is re-fitted to one cell per slot along its
 * direction (within the grid).
 */
internal fun PageItem.refittedAfterChange(before: LauncherWidget, grid: GridSpec): PageItem =
    when (val after = widget as? LauncherWidget ?: return this) {
        is LauncherWidget.Clock -> this
        is LauncherWidget.AppList -> {
            val old = before as? LauncherWidget.AppList ?: return this
            when {
                after.slots.size == old.slots.size && after.direction == old.direction -> this
                after.direction == ListDirection.HORIZONTAL ->
                    copy(spanX = clampSpanXToGrid(this, defaultAppListSpanXForSlots(after.slots.size), grid.columns))
                else ->
                    copy(spanY = clampSpanYToGrid(this, defaultAppListSpanY(after.slots.size), grid.rows))
            }
        }
    }
