package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import io.github.woxakv.koreaderlauncher.domain.model.CurrentBook
import io.github.woxakv.koreaderlauncher.presentation.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun CurrentBook.toUi(today: LocalDate = LocalDate.now()): CurrentBookUi = CurrentBookUi(
    title = title,
    author = author,
    coverBitmap = coverImageBytes?.let { bytes ->
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    },
    progressFraction = progress.percentRead,
    currentPage = progress.currentPage,
    totalPages = progress.totalPages,
    secondsRemaining = estimatedSecondsRemaining,
    openInKoreaderUri = bookContentUriString,
    accessNote = bookAccessNote,
    bookFilePath = bookFilePath,
    finishDate = estimatedFinishDays?.let { today.plusDays(it.toLong()) },
)

/** "48% Read". */
fun CurrentBookUi.percentLabel(resources: Resources): String =
    resources.getString(R.string.percent_read_label, (progressFraction * 100).toInt())

/** "3h 3m remaining", or null without an estimate. */
fun CurrentBookUi.remainingLabel(resources: Resources): String? = secondsRemaining?.let { seconds ->
    val totalMinutes = (seconds / 60).toInt()
    val hours = totalMinutes / 60
    if (hours > 0) {
        resources.getString(R.string.remaining_hours_minutes, hours, totalMinutes % 60)
    } else {
        resources.getString(R.string.remaining_minutes, totalMinutes)
    }
}

/** "Finish about 14 Dec", or null when it can't be told. */
fun CurrentBookUi.finishLabel(resources: Resources): String? = finishDate?.let {
    resources.getString(R.string.finish_about, it.format(DateTimeFormatter.ofPattern(resources.getString(R.string.date_day_month), Locale.getDefault())))
}

/** "Page 176 of 364". */
fun CurrentBookUi.pageLabel(resources: Resources): String =
    resources.getString(R.string.page_of, currentPage, totalPages)
