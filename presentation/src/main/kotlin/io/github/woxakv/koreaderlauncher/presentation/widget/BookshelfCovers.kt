package io.github.woxakv.koreaderlauncher.presentation.widget

import android.graphics.Bitmap
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfView
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_WIDTH
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.ShelfBook
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import kotlin.math.min
import kotlin.math.sqrt

/** What a Bookshelf widget draws. */
sealed interface BookshelfUi {
    data class Books(
        val books: List<ShelfBookUi>,
        val heading: String? = null,
        val set: Int = 0,
        val totalSets: Int = 1,
        val previousSet: Int = 0,
        val nextSet: Int = 0,
    ) : BookshelfUi
    data class Empty(val message: LibraryMessage) : BookshelfUi
}

class ShelfBookUi(
    val title: String,
    val cover: Bitmap,
    /** The title and the cover's marks in words. */
    val description: String,
    val tap: WidgetTap,
)

/** The pixel size of one 2:3 cover bitmap. */
data class CoverSize(
    val width: Int,
    val height: Int,
    /**
     * How large the tags (page count, series number, progress bar, check mark) are drawn, from 0 to 1: 1 is
     * their usual share of the cover, less keeps them from outgrowing the text next to the cover. See [tagScaleFor].
     */
    val tagScale: Float = 1f,
)

/**
 * A size at which [covers] bitmaps use no more than half of what one widget instance may hold, which
 * is `6 * screen width * screen height` bytes. Going over replaces the whole widget with an error.
 */
fun coverSize(screenWidth: Int, screenHeight: Int, covers: Int): CoverSize {
    val bytesPerCover = 3L * screenWidth * screenHeight / covers
    // 4 bytes a pixel, and a height of 1.5 widths.
    val width = min(COVER_MAX_WIDTH, sqrt(bytesPerCover / 6.0).toInt()).coerceAtLeast(2)
    return CoverSize(width, width * 3 / 2)
}

/**
 * Makes the cover bitmaps. Call it off the main thread and outside the composition, so that every
 * size variant of the widget shares the same bitmap objects, which then count once.
 */
fun BookshelfView.toUi(size: CoverSize, dark: Boolean, accent: Int? = null): BookshelfUi = when (this) {
    is BookshelfView.Books -> BookshelfUi.Books(
        heading = heading,
        set = set,
        totalSets = totalSets,
        previousSet = previousSet,
        nextSet = nextSet,
        books = books.map { it.toUi(size, dark, accent) },
    )
    is BookshelfView.Empty -> BookshelfUi.Empty(message)
}

/** Makes the cover bitmap; [accent] is ARGB or null. [details] are said after what the cover itself shows. */
internal fun ShelfBook.toUi(size: CoverSize, dark: Boolean, accent: Int?, vararg details: String?) = ShelfBookUi(
    title = title,
    cover = coverBitmap(coverPath, size, marks, dark, accent),
    description = listOfNotNull(coverDescription(title, marks), *details).joinToString(),
    tap = tap,
)
