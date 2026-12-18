package io.github.woxakv.koreaderlauncher.presentation.widget

import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.RectF
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max

private const val ROWS = 7 // days of week

internal const val LEFT_LABEL_WIDTH_PX = 60
internal const val TOP_LABEL_HEIGHT_PX = 24

/**
 * Column index (0-based from the oldest week) for [date], counted in
 * real Monday-Sunday calendar weeks back from the week containing
 * [thisMonday] — not a rolling "every 7 consecutive days" chunk, so a
 * date from a different calendar week than today never lands in
 * today's column.
 */
internal fun columnIndexFor(date: LocalDate, thisMonday: LocalDate, columns: Int): Int {
    val dateMonday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    val weeksBack = ChronoUnit.WEEKS.between(dateMonday, thisMonday).toInt()
    return columns - 1 - weeksBack
}

/**
 * Renders a GitHub-style contribution heatmap into a single [Bitmap]: weeks
 * as columns (oldest week at column 0, today's week last), days-of-week as
 * rows. Drawn as one bitmap via [Canvas] rather than nested Glance layout
 * views, since a widget grid of ~90+ individual Glance views is both slow to
 * compose and not how RemoteViews-backed widgets are meant to be built.
 *
 * @param buckets bucket index (0 until [BUCKET_COUNT]) per date, as produced by [assignBuckets].
 * @param days size of the window ending at [today] (must match what [buckets] was built with).
 * @param today the last day in the window (rendered at the bottom of the last column).
 * @param cellSizePx size in pixels of each (square) day cell, before the gap.
 * @param cellGapPx vertical gap in pixels between adjacent row cells.
 * @param cellGapHorizontalPx horizontal gap in pixels between adjacent column cells.
 * @param dark draw for a black background.
 * @param accent the accent (0xRRGGBB), or null for none: today's cell gets a ring in it (its level fill stays).
 */
fun render(
    buckets: Map<LocalDate, Int>,
    days: Int,
    today: LocalDate,
    cellSizePx: Int,
    cellGapPx: Int,
    cellGapHorizontalPx: Int,
    dark: Boolean = false,
    accent: Int? = null,
): Bitmap = render(
    buckets,
    days,
    today,
    HeatmapGeometry(
        cellWidthPx = cellSizePx,
        cellHeightPx = cellSizePx,
        gapXPx = cellGapHorizontalPx,
        gapYPx = cellGapPx,
        leftLabelPx = LEFT_LABEL_WIDTH_PX,
        topLabelPx = TOP_LABEL_HEIGHT_PX,
        labelTextPx = LABEL_TEXT_PX,
    ),
    dark,
    accent,
)

/**
 * The sizes a heatmap is drawn at, in pixels. Cells are square (see [fitted]); the model keeps a width and a
 * height so a drawing never assumes it. Labels are drawn at [labelTextPx].
 */
internal data class HeatmapGeometry(
    val cellWidthPx: Int,
    val cellHeightPx: Int,
    val gapXPx: Int,
    val gapYPx: Int,
    val leftLabelPx: Int,
    val topLabelPx: Int,
    val labelTextPx: Float,
) {
    companion object {
        /**
         * A geometry for [columns] weeks that fits a box of [boxWidthPx] x [boxHeightPx]. Cells are always
         * square, as large as both the columns and the rows allow: the design (square 16px cells, 18px labels)
         * is scaled to the box, and a box of another shape is letterboxed, never stretched. [textScale] (the
         * Reading text size) grows the labels and the room they take, not the cells.
         */
        fun fitted(boxWidthPx: Int, boxHeightPx: Int, columns: Int, textScale: Float = 1f): HeatmapGeometry {
            val designColStep = (DESIGN_CELL_PX + DESIGN_GAP_X_PX).toFloat()
            val designRowStep = (DESIGN_CELL_PX + DESIGN_GAP_Y_PX).toFloat()
            val designWidth = LEFT_LABEL_WIDTH_PX + columns * designColStep
            val designHeight = TOP_LABEL_HEIGHT_PX + ROWS * designRowStep
            val unit = minOf(boxWidthPx / designWidth, boxHeightPx / designHeight)
            val labelText = LABEL_TEXT_PX * unit * textScale
            val left = (LEFT_LABEL_WIDTH_PX * unit * textScale).toInt()
            val top = (TOP_LABEL_HEIGHT_PX * unit * maxOf(1f, textScale)).toInt()
            // The largest cell that fits across the columns and down the rows; its gaps keep the design's shape.
            val byWidth = (boxWidthPx - left) / columns / (designColStep / DESIGN_CELL_PX)
            val byHeight = (boxHeightPx - top) / ROWS / (designRowStep / DESIGN_CELL_PX)
            val cell = minOf(byWidth, byHeight).toInt().coerceAtLeast(1)
            val gapX = (cell * DESIGN_GAP_X_PX / DESIGN_CELL_PX.toFloat()).toInt()
            val gapY = (cell * DESIGN_GAP_Y_PX / DESIGN_CELL_PX.toFloat()).toInt()
            return HeatmapGeometry(
                cellWidthPx = cell,
                cellHeightPx = cell,
                gapXPx = gapX,
                gapYPx = gapY,
                leftLabelPx = left,
                topLabelPx = top,
                labelTextPx = labelText,
            )
        }
    }
}

private const val LABEL_TEXT_PX = 18f
private const val DESIGN_CELL_PX = 16
private const val DESIGN_GAP_X_PX = 8
private const val DESIGN_GAP_Y_PX = 2

internal fun render(
    buckets: Map<LocalDate, Int>,
    days: Int,
    today: LocalDate,
    geometry: HeatmapGeometry,
    dark: Boolean = false,
    accent: Int? = null,
    typeface: Typeface? = null,
): Bitmap {
    val fillColors = grayRamp(dark)
    val accent = accent?.let(AccentResolver::opaque)
    val columns = ceil(days / 7.0).toInt()
    val colStep = geometry.cellWidthPx + geometry.gapXPx
    val rowStep = geometry.cellHeightPx + geometry.gapYPx
    val cellGapHorizontalPx = geometry.gapXPx
    val cellGapPx = geometry.gapYPx
    val leftLabel = geometry.leftLabelPx
    val topLabel = geometry.topLabelPx
    val width = leftLabel + columns * colStep
    val height = topLabel + ROWS * rowStep
    val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = widgetColours(dark).secondaryText
        textSize = geometry.labelTextPx
        // The Custom font, when one is set.
        if (typeface != null) this.typeface = typeface
    }
    val cornerRadius = minOf(geometry.cellWidthPx, geometry.cellHeightPx) / 4f
    val todayRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    // The last day in the window (today) sits at the bottom of the last
    // (rightmost) column; walking backwards from today fills columns from
    // the right, row-by-row, so the oldest week naturally lands at column 0.
    for (i in 0 until days) {
        val date = today.minusDays(i.toLong())
        val bucket = buckets[date] ?: 0
        val column = columnIndexFor(date, thisMonday, columns)
        val row = date.dayOfWeek.value - 1 // Monday=1..Sunday=7 -> Monday=0..Sunday=6

        val left = leftLabel + column * colStep + cellGapHorizontalPx / 2f
        val top = topLabel + row * rowStep + cellGapPx / 2f
        val rect = RectF(left, top, left + geometry.cellWidthPx, top + geometry.cellHeightPx)

        fillPaint.color = fillColors[bucket.coerceIn(0, fillColors.size - 1)]
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
        if (accent != null && i == 0) {
            val ring = max(2f, minOf(geometry.cellWidthPx, geometry.cellHeightPx) / 8f)
            val half = ring / 2
            todayRing.color = accent
            todayRing.strokeWidth = ring
            canvas.drawRoundRect(
                RectF(rect).apply { inset(half, half) },
                cornerRadius, cornerRadius, todayRing,
            )
        }
    }

    // Day and month names in the App language.
    val locale = Locale.getDefault()
    val dayRowLabels = mapOf(0 to DayOfWeek.MONDAY, 3 to DayOfWeek.THURSDAY, 6 to DayOfWeek.SUNDAY)
    for ((row, day) in dayRowLabels) {
        val text = day.getDisplayName(TextStyle.SHORT, locale)
        val baselineY = topLabel + row * rowStep + geometry.cellHeightPx / 2f + labelPaint.textSize / 3f
        canvas.drawText(text, 0f, baselineY, labelPaint)
    }

    val monthStartColumns = (0 until columns).mapNotNull { column ->
        val columnMonday = thisMonday.minusDays(((columns - 1 - column) * 7).toLong())
        val firstOfMonth = (0..6L).map { columnMonday.plusDays(it) }.firstOrNull { it.dayOfMonth == 1 }
        firstOfMonth?.let { column to it.monthValue }
    }
    monthStartColumns.forEach { (column, monthValue) ->
        val x = (leftLabel + column * colStep).toFloat()
        canvas.drawText(Month.of(monthValue).getDisplayName(TextStyle.SHORT, locale), x, topLabel - 8f * geometry.labelTextPx / LABEL_TEXT_PX, labelPaint)
    }

    return bitmap
}

/**
 * The heatmap of the last [days] days for a widget of [size], filling the box inside its padding ([paddingHorizontalDp] and [paddingVerticalDp], the External spacing) as far as square cells
 * let it: cells grow with the widget, labels with [textScale]. The bitmap is held to what one widget may weigh (half of `6 * screen width * screen height`
 * bytes), by drawing smaller, which the widget then scales up.
 */
fun renderHeatmapFor(
    buckets: Map<LocalDate, Int>,
    today: LocalDate,
    days: Int,
    size: androidx.compose.ui.unit.DpSize,
    textScale: Float,
    density: Float,
    screenWidthPx: Int,
    screenHeightPx: Int,
    dark: Boolean,
    accent: Int?,
    typeface: Typeface? = null,
    paddingHorizontalDp: Int = 0,
    paddingVerticalDp: Int = 0,
): Bitmap {
    val columns = ceil(days / 7.0).toInt()
    var boxWidth = ((size.width.value - 2 * paddingHorizontalDp) * density).toInt().coerceAtLeast(columns * 4)
    var boxHeight = ((size.height.value - 2 * paddingVerticalDp) * density).toInt().coerceAtLeast(ROWS * 4)
    val budget = 3L * screenWidthPx * screenHeightPx
    val bytes = 4L * boxWidth * boxHeight
    if (bytes > budget) {
        val shrink = kotlin.math.sqrt(budget.toDouble() / bytes)
        boxWidth = (boxWidth * shrink).toInt()
        boxHeight = (boxHeight * shrink).toInt()
    }
    return render(
        buckets,
        days,
        today,
        HeatmapGeometry.fitted(boxWidth, boxHeight, columns, textScale),
        dark,
        accent,
        typeface,
    )
}
