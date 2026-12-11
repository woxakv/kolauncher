package io.github.woxakv.koreaderlauncher.domain.page

/**
 * Range of the user's grid cell size, in dp (stored in LauncherSettingsRepository). A bigger cell
 * means fewer, larger cells on a Page.
 */
object GridSettings {
    const val DEFAULT_CELL_SIZE_DP = 48
    const val MIN_CELL_SIZE_DP = 32
    const val MAX_CELL_SIZE_DP = 96
    const val CELL_SIZE_STEP_DP = 8

    fun coerceCellSize(cellSizeDp: Int): Int = cellSizeDp.coerceIn(MIN_CELL_SIZE_DP, MAX_CELL_SIZE_DP)

    /** The space between the screen edge and the grid on each side, in dp. */
    const val DEFAULT_PAGE_MARGIN_DP = 16
    const val MIN_PAGE_MARGIN_DP = 0
    const val MAX_PAGE_MARGIN_DP = 48
    const val PAGE_MARGIN_STEP_DP = 8

    fun coercePageMargin(marginDp: Int): Int = marginDp.coerceIn(MIN_PAGE_MARGIN_DP, MAX_PAGE_MARGIN_DP)
}
