package io.github.woxakv.koreaderlauncher.domain.page

import kotlin.math.roundToInt

/**
 * A Page grid of [columns] x [rows] cells that together fill [widthPx] x [heightPx] exactly: the
 * pixels left over after whole cells of the chosen size are shared across the columns and rows, so
 * cells are a little wider or taller than that size and no blank band is left.
 *
 * Every edge is `index * area / count`, so neighbours always meet and the last cell ends at the
 * edge of the area, whatever the rounding.
 */
data class FittedGrid(val columns: Int, val rows: Int, val widthPx: Int, val heightPx: Int) {
    private fun edge(index: Int, count: Int, area: Int): Int = (index.toLong() * area / count).toInt()

    /** The x of the line before column [index] (the last one, at [columns], is the right edge). */
    fun columnEdge(index: Int): Int = edge(index, columns, widthPx)

    /** The y of the line before row [index]. */
    fun rowEdge(index: Int): Int = edge(index, rows, heightPx)

    /** The footprint ([col], [row]) x ([spanX], [spanY]), relative to the grid's top-left corner. */
    fun bounds(col: Int, row: Int, spanX: Int, spanY: Int): GridBounds {
        val left = edge(col, columns, widthPx)
        val top = edge(row, rows, heightPx)
        return GridBounds(
            left = left,
            top = top,
            width = edge(col + spanX, columns, widthPx) - left,
            height = edge(row + spanY, rows, heightPx) - top,
        )
    }

    /** The column [x] falls in, kept on the grid. */
    fun columnAt(x: Float): Int = (x * columns / widthPx).toInt().coerceIn(0, columns - 1)

    /** The row [y] falls in, kept on the grid. */
    fun rowAt(y: Float): Int = (y * rows / heightPx).toInt().coerceIn(0, rows - 1)

    /** A horizontal drag of [px] in whole cells, rounded to the nearest. */
    fun cellsAcross(px: Float): Int = (px * columns / widthPx).roundToInt()

    /** A vertical drag of [px] in whole cells, rounded to the nearest. */
    fun cellsDown(px: Float): Int = (px * rows / heightPx).roundToInt()
}
