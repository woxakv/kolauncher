package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

import androidx.compose.ui.graphics.ImageBitmap

data class CurrentBookUi(
    val title: String,
    val author: String?,
    val coverBitmap: ImageBitmap?,
    val progressFraction: Float,
    val percentLabel: String,
    val currentPage: Int,
    val totalPages: Int,
    /** What [currentPage] and [totalPages] count - "Page" for a KOReader book. */
    val unitLabel: String,
    /** Null when no estimate is available - the card omits the line entirely rather than showing filler text. */
    val timeRemainingLabel: String?,
    val openInKoreaderUri: String?,
    val accessNote: String?,
    /** See [io.github.woxakv.koreaderlauncher.domain.model.CurrentBook.bookFilePath]. */
    val bookFilePath: String? = null,
    /** "Finish about 14 Dec" at the recent reading habit; null when it can't be told. */
    val finishLabel: String? = null,
)
