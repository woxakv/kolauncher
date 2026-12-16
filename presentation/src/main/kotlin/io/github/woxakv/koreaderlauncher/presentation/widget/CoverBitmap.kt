package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.CornerPathEffect
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import io.github.woxakv.koreaderlauncher.domain.library.CoverMarks
import io.github.woxakv.koreaderlauncher.presentation.R
import java.math.BigDecimal
import kotlin.math.min
import kotlin.math.roundToInt

/** How much of a cover bitmap's width the cover itself takes; the rest holds the shadow and tags. */
internal const val COVER_ART_WIDTH = 0.92f

// Everything below is a fraction of the bitmap's width, so marks scale with the cover.
private const val ART_LEFT = 0.02f
private const val ART_TOP = 0.07f
// About 6dp at a typical cover (the Bookshelf's 8dp before): the corner is a share of the bitmap's width.
private const val CORNER = 0.053f
private const val BORDER = 0.02f
private const val SHADOW = 0.04f
/** The size of the text on a cover (page count, series number) as a share of the cover bitmap's width. */
internal const val COVER_TEXT_SIZE = 0.13f
private const val BADGE_HEIGHT = 0.18f
private const val BADGE_PADDING = 0.04f
private const val BADGE_CORNER = 0.05f
private const val LINE = 0.014f
private const val SERIES_OVERHANG = 0.05f
private const val PAGES_OVERHANG = 0.025f
private const val INSET = 0.06f
private const val BAR_HEIGHT = 0.085f
private const val CHECK_RADIUS = 0.1f

/** The smallest the tags are drawn, as a share of their usual size. */
private const val MIN_TAG_SCALE = 0.3f

// Steps of the shared gray ramp: the cover's placeholder, its shadow and the progress fill.
private const val PLACEHOLDER_STEP = 0
private const val SHADOW_STEP = 1
private const val BAR_STEP = 2

/** "#3", or "#1.5" for a book between two others. */
internal fun seriesTag(number: Double): String = "#" + BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()

/** The title and everything marked on the cover, for a screen reader. */
internal fun coverDescription(resources: Resources, title: String, marks: CoverMarks): String = listOfNotNull(
    title,
    when {
        marks.finished -> resources.getString(R.string.cover_finished)
        marks.progress > 0f -> resources.getString(R.string.cover_percent_read, (marks.progress * 100).roundToInt())
        else -> resources.getString(R.string.cover_unread)
    },
    marks.pageCount?.let { resources.getQuantityString(R.plurals.page_count, it, it) },
    marks.seriesNumber?.let { resources.getString(R.string.cover_series, seriesTag(it)) },
).joinToString()

/**
 * A cover as KOReader marks it, drawn whole into one bitmap of [size]: border and drop shadow, a
 * progress bar bottom left (a check mark once finished), the page count bottom right and the series
 * number top right. [path] is the cover image; without one to read the cover is plain.
 */
internal fun coverBitmap(
    path: String?,
    size: CoverSize,
    marks: CoverMarks,
    dark: Boolean,
    accent: Int? = null,
    bare: Boolean = false,
): Bitmap = coverBitmap(path?.let(BitmapFactory::decodeFile), size, marks, dark, accent, bare)

/**
 * The same marks around an already decoded cover. [accent] is ARGB, or null for none. A [bare] cover has
 * only its border and shadow, for a cover that is part of a Stack.
 */
internal fun coverBitmap(
    source: Bitmap?,
    size: CoverSize,
    marks: CoverMarks,
    dark: Boolean,
    accent: Int? = null,
    bare: Boolean = false,
): Bitmap {
    val output = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val unit = size.width.toFloat()
    // Border, shadow, tags and bar are sized from a reference cover at most, so every cover has the same.
    val mark = size.markUnit()
    val foreground = if (dark) Color.WHITE else Color.BLACK
    val paper = if (dark) Color.BLACK else Color.WHITE
    val artWidth = unit * COVER_ART_WIDTH
    val art = RectF(unit * ART_LEFT, unit * ART_TOP, unit * ART_LEFT + artWidth, unit * ART_TOP + artWidth * 1.5f)

    val ramp = grayRamp(dark)
    val accent = accent?.let(AccentResolver::opaque)
    val tag = size.tagScale.coerceIn(MIN_TAG_SCALE, 1f)
    drawArt(canvas, art, mark, source, foreground, ramp[PLACEHOLDER_STEP], ramp[SHADOW_STEP])
    if (bare) return output

    val pages = marks.pageCount?.let { count ->
        drawBadge(canvas, "${count}p", mark, tag, foreground, paper, face = size.typeface) { width ->
            val right = art.right + mark * PAGES_OVERHANG
            val bottom = art.bottom - mark * INSET
            RectF(right - width, bottom - mark * BADGE_HEIGHT * tag, right, bottom)
        }
    }
    marks.seriesNumber?.let { number ->
        drawBadge(canvas, seriesTag(number), mark, tag, foreground, paper, accent, size.typeface) { width ->
            val right = art.right + mark * SERIES_OVERHANG
            val top = art.top - mark * SERIES_OVERHANG
            RectF(right - width, top, right, top + mark * BADGE_HEIGHT * tag)
        }
    }

    if (marks.finished) {
        drawCheck(canvas, art, mark, tag, foreground, paper)
    } else {
        val right = pages?.let { it.left - mark * BADGE_PADDING * tag } ?: (art.right - mark * INSET)
        // Level with the middle of the page badge.
        val middle = art.bottom - mark * (INSET + BADGE_HEIGHT * tag / 2)
        val bar = RectF(
            art.left + mark * INSET,
            middle - mark * BAR_HEIGHT * tag / 2,
            right,
            middle + mark * BAR_HEIGHT * tag / 2,
        )
        drawBar(canvas, bar, mark, marks.progress, foreground, paper, accent ?: ramp[BAR_STEP])
    }
    return output
}

/** The shadow, then the cover image cropped to [art] with rounded corners, then its border. */
private fun drawArt(
    canvas: Canvas,
    art: RectF,
    unit: Float,
    source: Bitmap?,
    foreground: Int,
    placeholder: Int,
    shadowColour: Int,
) {
    val corner = unit * CORNER
    val shadow = RectF(art).apply { offset(unit * SHADOW, unit * SHADOW) }
    canvas.drawRoundRect(shadow, corner, corner, fill(shadowColour))

    val paint = fill(placeholder)
    if (source != null) {
        val scale = maxOf(art.width() / source.width, art.height() / source.height)
        paint.isFilterBitmap = true
        paint.shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(art.centerX() - source.width * scale / 2, art.centerY() - source.height * scale / 2)
                },
            )
        }
    }
    canvas.drawRoundRect(art, corner, corner, paint)
    canvas.drawRoundRect(art, corner, corner, stroke(foreground, unit * BORDER))
}

/** Draws [text] on a small box that [place] positions given its width, and returns that box. [accent] outlines it. */
private fun drawBadge(
    canvas: Canvas,
    text: String,
    unit: Float,
    tag: Float,
    foreground: Int,
    paper: Int,
    accent: Int? = null,
    face: Typeface? = null,
    place: (width: Float) -> RectF,
): RectF {
    val textPaint = fill(foreground).apply {
        textSize = unit * COVER_TEXT_SIZE * tag
        typeface = boldFace(face)
        textAlign = Paint.Align.CENTER
    }
    val box = place(textPaint.measureText(text) + unit * BADGE_PADDING * tag * 2)
    val corner = unit * BADGE_CORNER * tag
    canvas.drawRoundRect(box, corner, corner, fill(paper))
    // The accent outline is heavier too, so the badge never depends on colour alone.
    canvas.drawRoundRect(box, corner, corner, if (accent != null) stroke(accent, unit * LINE * 2) else stroke(foreground, unit * LINE))
    val baseline = box.centerY() - (textPaint.ascent() + textPaint.descent()) / 2
    canvas.drawText(text, box.centerX(), baseline, textPaint)
    return box
}

private fun drawBar(canvas: Canvas, bar: RectF, unit: Float, progress: Float, foreground: Int, paper: Int, fillColour: Int) {
    val corner = bar.height() / 2
    canvas.drawRoundRect(bar, corner, corner, fill(paper))
    if (progress > 0f) {
        canvas.save()
        canvas.clipRect(bar.left, bar.top, bar.left + bar.width() * min(progress, 1f), bar.bottom)
        canvas.drawRoundRect(bar, corner, corner, fill(fillColour))
        canvas.restore()
    }
    canvas.drawRoundRect(bar, corner, corner, stroke(foreground, unit * LINE))
}

private fun drawCheck(canvas: Canvas, art: RectF, unit: Float, tag: Float, foreground: Int, paper: Int) {
    val radius = unit * CHECK_RADIUS * tag
    val x = art.left + unit * INSET + radius
    val y = art.bottom - unit * INSET - radius
    canvas.drawCircle(x, y, radius, fill(foreground))
    canvas.drawCircle(x, y, radius, stroke(paper, unit * LINE))
    val tick = Path().apply {
        moveTo(x - radius * 0.5f, y)
        lineTo(x - radius * 0.1f, y + radius * 0.4f)
        lineTo(x + radius * 0.5f, y - radius * 0.35f)
    }
    canvas.drawPath(tick, stroke(paper, radius * 0.25f))
}

private fun boldFace(face: Typeface?): Typeface = face?.let { Typeface.create(it, Typeface.BOLD) } ?: Typeface.DEFAULT_BOLD

private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }

private fun stroke(color: Int, width: Float) = fill(color).apply {
    style = Paint.Style.STROKE
    strokeWidth = width
}

/** The size marks (border, shadow, tags, bar) are drawn from: the cover's width, but no more than a reference cover's. */
internal fun CoverSize.markUnit(): Float =
    if (density > 0f) min(width.toFloat(), REFERENCE_COVER_DP * density) else width.toFloat()

/** A cover this wide, in dp, is where marks stop growing: bigger covers keep the same marks. */
private const val REFERENCE_COVER_DP = 100f

/**
 * A Stack as KOReader's CoverBrowser draws a folder or series: its first book's cover, a grey plate
 * with a tab along the bottom holding [name] (two lines at most), and a "\u00d7[count]" badge top right.
 */
internal fun stackTileBitmap(coverPath: String?, name: String, count: Int, size: CoverSize, dark: Boolean): Bitmap {
    // The cover with its border and shadow, no marks.
    val output = coverBitmap(coverPath, size, CoverMarks(), dark, bare = true)
    val canvas = Canvas(output)
    val unit = size.width.toFloat()
    val mark = size.markUnit()
    val foreground = if (dark) Color.WHITE else Color.BLACK
    val paper = if (dark) Color.BLACK else Color.WHITE
    val ramp = grayRamp(dark)
    val artWidth = unit * COVER_ART_WIDTH
    val art = RectF(unit * ART_LEFT, unit * ART_TOP, unit * ART_LEFT + artWidth, unit * ART_TOP + artWidth * 1.5f)
    val tag = size.tagScale.coerceIn(MIN_TAG_SCALE, 1f)

    val pad = mark * STACK_PLATE_PADDING
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foreground
        textSize = mark * STACK_NAME_SIZE
        typeface = boldFace(size.typeface)
    }
    // The plate runs to the edges of the cover, so its outline is the cover's own.
    val inset = 0f
    val plateWidth = art.width() - inset * 2
    val layout = StaticLayout.Builder.obtain(name, 0, name.length, textPaint, (plateWidth - pad * 2).toInt().coerceAtLeast(1))
        .setMaxLines(2)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
    val plate = RectF(art.left + inset, art.bottom - inset - layout.height - pad * 2, art.right - inset, art.bottom - inset)
    val corner = mark * CORNER
    val line = mark * BORDER
    // One outline for the tab and the plate, so they read as a single folder tab with a slanted edge.
    val tabTop = plate.top - mark * STACK_TAB_HEIGHT
    val tabRight = plate.left + plateWidth * STACK_TAB_WIDTH
    val slant = mark * STACK_TAB_HEIGHT
    val outline = Path().apply {
        moveTo(plate.left, plate.bottom)
        lineTo(plate.left, tabTop)
        lineTo(tabRight, tabTop)
        lineTo(tabRight + slant, plate.top)
        lineTo(plate.right, plate.top)
        lineTo(plate.right, plate.bottom)
        close()
    }
    val round = CornerPathEffect(corner)
    canvas.drawPath(outline, fill(ramp[PLACEHOLDER_STEP]).apply { pathEffect = round })
    canvas.drawPath(outline, stroke(foreground, line).apply { pathEffect = round; strokeJoin = Paint.Join.ROUND })
    canvas.save()
    canvas.translate(plate.left + pad, plate.top + pad)
    layout.draw(canvas)
    canvas.restore()

    drawBadge(canvas, "\u00d7$count", mark, tag, foreground, paper) { width ->
        val right = art.right + mark * SERIES_OVERHANG
        val top = art.top - mark * SERIES_OVERHANG
        RectF(right - width, top, right, top + mark * BADGE_HEIGHT * tag)
    }
    return output
}

private const val STACK_NAME_SIZE = 0.13f
private const val STACK_PLATE_PADDING = 0.05f
private const val STACK_TAB_HEIGHT = 0.06f
private const val STACK_TAB_WIDTH = 0.35f
