package io.github.woxakv.koreaderlauncher.domain.library

/**
 * The Cover size a user picks for a widget that shows covers (see GLOSSARY.md). Auto fills the room
 * the widget has; Large and Extra large draw bigger covers.
 */
enum class CoverSizeChoice(
    val label: String,
    /** Currently Reading: the share of the height inside the padding the cover takes. */
    val heightShare: Float,
    /** Bookshelf: how many times larger each cover is drawn than the rows and columns alone give. */
    val shelfScale: Float,
) {
    AUTO("Auto", 0.6f, 1f),
    LARGE("Large", 0.8f, 1.5f),
    EXTRA_LARGE("Extra large", 1f, 2f),
}

/** One Currently Reading widget's settings. */
data class CurrentlyReadingSettings(
    val coverSize: CoverSizeChoice = CoverSizeChoice.AUTO,
    /** Off draws only the text, across the whole widget. */
    val showCover: Boolean = true,
)

/**
 * How big Currently Reading draws its cover, in dp. The cover is 2:3 and as tall as [CoverSizeChoice.heightShare]
 * of the height inside the padding, never shorter than [MIN_HEIGHT] (the size it always had, so a small widget is
 * unchanged), and never wider than [MAX_WIDTH_SHARE] of the widget so the text keeps its room.
 */
object CurrentlyReadingCover {
    const val MIN_HEIGHT = 84f
    const val MAX_WIDTH_SHARE = 0.55f

    data class Box(val widthDp: Float, val heightDp: Float)

    fun box(widgetWidthDp: Float, widgetHeightDp: Float, size: CoverSizeChoice, paddingDp: Float = 12f): Box {
        val inner = (widgetHeightDp - 2 * paddingDp).coerceAtLeast(0f)
        var height = maxOf(MIN_HEIGHT, size.heightShare * inner)
        var width = height * 2f / 3f
        val maxWidth = widgetWidthDp * MAX_WIDTH_SHARE
        if (maxWidth > 0f && width > maxWidth && height > MIN_HEIGHT) {
            // Narrow and tall: shrink to the width share, but never below what it always was.
            width = maxOf(maxWidth, MIN_HEIGHT * 2f / 3f)
            height = width * 3f / 2f
        }
        return Box(width, height)
    }
}
