package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

import androidx.compose.ui.graphics.ImageBitmap
import java.time.LocalDate

data class CurrentBookUi(
    val title: String,
    val author: String?,
    val coverBitmap: ImageBitmap?,
    val progressFraction: Float,
    val currentPage: Int,
    val totalPages: Int,
    /** Null when no estimate is available - the card omits the line entirely rather than showing filler text. */
    val secondsRemaining: Long?,
    val openInKoreaderUri: String?,
    val accessNote: String?,
    /** See [io.github.woxakv.koreaderlauncher.domain.model.CurrentBook.bookFilePath]. */
    val bookFilePath: String? = null,
    /** When the book gets finished at the recent reading habit; null when it can't be told. */
    val finishDate: LocalDate? = null,
)
