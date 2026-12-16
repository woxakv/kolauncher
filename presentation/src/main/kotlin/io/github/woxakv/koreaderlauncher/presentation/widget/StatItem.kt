package io.github.woxakv.koreaderlauncher.presentation.widget

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary
import io.github.woxakv.koreaderlauncher.presentation.R
import java.util.Locale

enum class StatItem {
    DAILY_AVG_MINUTES,
    STREAK,
    WEEKS_STREAK,
    MINUTES_TODAY,
    PAGES_TODAY,
    THIS_MONTH,
    THIS_WEEK,
    THIS_YEAR,
    ALL_TIME,
    PAGES_PER_MINUTE,
    BOOKS_FINISHED,
}

val DEFAULT_STAT_ROWS: List<List<StatItem>> = listOf(
    listOf(StatItem.DAILY_AVG_MINUTES, StatItem.STREAK, StatItem.MINUTES_TODAY, StatItem.PAGES_TODAY),
    listOf(StatItem.THIS_MONTH, StatItem.THIS_WEEK),
)

// In-app-only (Home/Stats) 5-tile row 1 — adds Weeks Streak. Widgets must
// keep using DEFAULT_STAT_ROWS unchanged; they're already tight on space on
// a narrow e-ink screen.
val IN_APP_STAT_ROWS: List<List<StatItem>> = listOf(
    listOf(StatItem.DAILY_AVG_MINUTES, StatItem.STREAK, StatItem.WEEKS_STREAK, StatItem.MINUTES_TODAY, StatItem.PAGES_TODAY),
    listOf(StatItem.THIS_MONTH, StatItem.THIS_WEEK),
)

/** The in-app Stats tiles that look at the whole history. */
val IN_APP_LIBRARY_STAT_ROW: List<StatItem> = listOf(StatItem.PAGES_PER_MINUTE, StatItem.BOOKS_FINISHED)

internal fun formatDurationLabel(minutes: Int, resources: Resources): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) {
        resources.getString(R.string.duration_hours_minutes, hours, mins)
    } else {
        resources.getString(R.string.duration_minutes, mins)
    }
}

private fun timeAndPages(minutes: Int, pages: Int, resources: Resources): String = resources.getString(
    R.string.time_and_pages,
    formatDurationLabel(minutes, resources),
    resources.getQuantityString(R.plurals.page_count, pages, pages),
)

@get:StringRes
val StatItem.labelRes: Int
    get() = when (this) {
        StatItem.DAILY_AVG_MINUTES -> R.string.stat_daily_average
        StatItem.STREAK -> R.string.stat_days_streak
        StatItem.WEEKS_STREAK -> R.string.stat_weeks_streak
        StatItem.MINUTES_TODAY -> R.string.stat_minutes_today
        StatItem.PAGES_TODAY -> R.string.stat_pages_today
        StatItem.THIS_MONTH -> R.string.stat_this_month
        StatItem.THIS_WEEK -> R.string.stat_this_week
        StatItem.THIS_YEAR -> R.string.stat_this_year
        StatItem.ALL_TIME -> R.string.stat_all_time
        StatItem.PAGES_PER_MINUTE -> R.string.stat_pages_per_minute
        StatItem.BOOKS_FINISHED -> R.string.stat_books_finished
    }

fun StatItem.label(resources: Resources): String = resources.getString(labelRes)

fun StatItem.value(summary: ReadingStatsSummary, resources: Resources): String = when (this) {
    StatItem.DAILY_AVG_MINUTES -> resources.getString(R.string.duration_minutes_long, summary.avgMinutesLast7Days)
    StatItem.STREAK -> summary.streakDays.toString()
    StatItem.WEEKS_STREAK -> summary.weeksStreak.toString()
    StatItem.MINUTES_TODAY -> summary.minutesToday.toString()
    StatItem.PAGES_TODAY -> summary.pagesToday.toString()
    StatItem.THIS_MONTH -> timeAndPages(summary.minutesThisMonth, summary.pagesThisMonth, resources)
    StatItem.THIS_WEEK -> timeAndPages(summary.minutesThisWeek, summary.pagesThisWeek, resources)
    StatItem.THIS_YEAR -> timeAndPages(summary.minutesThisYear, summary.pagesThisYear, resources)
    StatItem.ALL_TIME -> timeAndPages(summary.minutesAllTime, summary.pagesAllTime, resources)
    StatItem.PAGES_PER_MINUTE -> summary.pagesPerMinute?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "—"
    StatItem.BOOKS_FINISHED -> summary.booksFinished?.toString() ?: "—"
}
