package io.github.woxakv.koreaderlauncher.domain.highlights

import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import io.github.woxakv.koreaderlauncher.core.time.today
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.Notice
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import kotlinx.coroutines.flow.first
import kotlin.random.Random

/** Everything a Highlight of the day widget displays. A tap anywhere on it follows [tap]. */
sealed interface HighlightOfTheDay {
    val tap: WidgetTap

    data class Highlight(
        val text: String,
        val note: String?,
        val bookTitle: String,
        override val tap: WidgetTap,
    ) : HighlightOfTheDay

    data class Empty(val message: LibraryMessage) : HighlightOfTheDay {
        override val tap: WidgetTap get() = message.tap
    }
}

/**
 * One passage the user highlighted in KOReader, the same all day: the day picks it from every highlight of
 * the Library, in a fixed order, so a redraw doesn't change it. A highlight made later can change which one a
 * day lands on.
 */
class GetHighlightOfTheDayUseCase(
    private val library: LibraryRepository,
    private val time: TimeProvider,
) {
    suspend operator fun invoke(): HighlightOfTheDay {
        val status = library.status.first()
        if (!status.koreaderAccess) return HighlightOfTheDay.Empty(LibraryMessage.NO_KOREADER_ACCESS)
        val books = library.books.first()
        val all = books
            .sortedBy { it.path }
            .flatMap { book -> book.highlights.map { book to it } }
        if (all.isEmpty()) {
            return HighlightOfTheDay.Empty(
                LibraryMessage(if (status.scanned) Notice.NoHighlights else Notice.StillScanningLibrary),
            )
        }
        val (book, highlight) = all[Random(time.today().toEpochDay()).nextInt(all.size)]
        return HighlightOfTheDay.Highlight(
            text = highlight.text,
            note = highlight.note,
            bookTitle = book.displayTitle,
            tap = book.openTap(),
        )
    }

    private fun LibraryBook.openTap() = WidgetTap.OpenBook(path, contentUri)
}
