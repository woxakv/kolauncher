package io.github.woxakv.koreaderlauncher.presentation.widget

import android.content.res.Resources
import android.graphics.Bitmap
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfView
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_WIDTH
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.ShelfBook
import io.github.woxakv.koreaderlauncher.domain.library.ShelfStack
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
        /** False for Stacks, whose names are in their pictures. */
        val titlesShown: Boolean = true,
    ) : BookshelfUi
    data class Empty(val message: LibraryMessage) : BookshelfUi
}

class ShelfBookUi(
    val title: String,
    val cover: Bitmap,
    /** The title and the cover's marks in words. */
    val description: String,
    val tap: WidgetTap,
    /** Whether the widget draws [title] under the cover; a Stack has its name in the picture. */
    val titleShown: Boolean = true,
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
    /**
     * The screen's density, to hold borders, shadows, tags and bars to one size across covers (see [markUnit]);
     * 0 sizes them from each cover's own width.
     */
    val density: Float = 0f,
    /** The Custom font of the tags and Stack names, or null for the system font. */
    val typeface: android.graphics.Typeface? = null,
)

/**
 * A size at which [covers] bitmaps use no more than half of what one widget instance may hold, which
 * is `6 * screen width * screen height` bytes. Going over replaces the whole widget with an error.
 */
fun coverSize(screenWidth: Int, screenHeight: Int, covers: Int, density: Float = 0f): CoverSize {
    val bytesPerCover = 3L * screenWidth * screenHeight / covers
    // 4 bytes a pixel, and a height of 1.5 widths.
    val width = min(COVER_MAX_WIDTH, sqrt(bytesPerCover / 6.0).toInt()).coerceAtLeast(2)
    return CoverSize(width, width * 3 / 2, density = density)
}

/**
 * Makes the cover bitmaps. Call it off the main thread and outside the composition, so that every
 * size variant of the widget shares the same bitmap objects, which then count once.
 */
fun BookshelfView.toUi(resources: Resources, size: CoverSize, dark: Boolean, accent: Int? = null): BookshelfUi = when (this) {
    is BookshelfView.Books -> BookshelfUi.Books(
        heading = heading?.text(resources),
        set = set,
        totalSets = totalSets,
        previousSet = previousSet,
        nextSet = nextSet,
        books = books.map { it.toUi(resources, size, dark, accent) },
    )
    // A Stack is drawn where a book would be: its first cover on a tab holding its name, with its count.
    is BookshelfView.Stacks -> BookshelfUi.Books(
        heading = heading?.text(resources),
        set = set,
        totalSets = totalSets,
        previousSet = previousSet,
        nextSet = nextSet,
        books = stacks.map { it.toUi(resources, size, dark) },
        titlesShown = false,
    )
    is BookshelfView.Empty -> BookshelfUi.Empty(message)
}

internal fun ShelfStack.toUi(resources: Resources, size: CoverSize, dark: Boolean): ShelfBookUi {
    val name = name.text(resources)
    return ShelfBookUi(
        title = name,
        cover = stackTileBitmap(covers.firstOrNull()?.coverPath, name, count, size, dark),
        description = "$name, ${resources.getQuantityString(R.plurals.book_count, count, count)}",
        tap = tap,
        titleShown = false,
    )
}

/** Makes the cover bitmap; [accent] is ARGB or null. [details] are said after what the cover itself shows. */
internal fun ShelfBook.toUi(resources: Resources, size: CoverSize, dark: Boolean, accent: Int?, vararg details: String?) = ShelfBookUi(
    title = title,
    cover = coverBitmap(coverPath, size, marks, dark, accent),
    description = listOfNotNull(coverDescription(resources, title, marks), *details).joinToString(),
    tap = tap,
)
