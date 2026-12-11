package io.github.woxakv.koreaderlauncher.domain.page

private var nextTestId = 0

/** A Clock item at the given footprint, with a fresh id unless one is given. */
internal fun item(
    col: Int,
    row: Int,
    spanX: Int = 1,
    spanY: Int = 1,
    zIndex: Int = 0,
    id: String = "item-${nextTestId++}",
) = PageItem(
    id = id,
    col = col,
    row = row,
    spanX = spanX,
    spanY = spanY,
    zIndex = zIndex,
    widget = LauncherWidget.Clock(),
)
