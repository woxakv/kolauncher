package io.github.woxakv.koreaderlauncher.domain.apps

/** How big an app's icon is drawn. */
enum class IconSize { SMALL, MEDIUM, LARGE, EXTRA_LARGE }

enum class ArrangementKind { LIST, GRID }

/**
 * How an App List or the app drawer lays its apps out. A List says where its [icons] go; a Grid always
 * has icons, with the name under them or [gridLabels] off for icons alone, and [columns] across. [size]
 * is null until the user picks one, which follows what suits the arrangement ([iconSize]).
 */
data class Arrangement(
    val kind: ArrangementKind = ArrangementKind.LIST,
    val icons: IconPosition = IconPosition.OFF,
    val gridLabels: Boolean = true,
    val columns: Int = DEFAULT_COLUMNS,
    val size: IconSize? = null,
) {
    init {
        require(columns in COLUMNS) { "columns must be in $COLUMNS" }
    }

    val isGrid: Boolean get() = kind == ArrangementKind.GRID

    val showsIcon: Boolean get() = isGrid || icons != IconPosition.OFF

    val showsLabel: Boolean get() = if (isGrid) gridLabels else icons != IconPosition.ONLY

    /** Icons that stand alone, or fill a Grid, are drawn larger unless the user chose a size. */
    val iconSize: IconSize
        get() = size ?: if (isGrid || icons == IconPosition.ONLY) IconSize.LARGE else IconSize.MEDIUM

    fun withColumns(count: Int): Arrangement = copy(columns = coerceColumns(count))

    companion object {
        val COLUMNS = 2..6
        const val DEFAULT_COLUMNS = 4

        fun coerceColumns(count: Int): Int = count.coerceIn(COLUMNS)
    }
}
