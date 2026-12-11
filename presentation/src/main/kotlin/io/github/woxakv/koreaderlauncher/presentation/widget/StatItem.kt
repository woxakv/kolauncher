package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary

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

private fun formatDurationLabel(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

fun StatItem.label(): String = when (this) {
    StatItem.DAILY_AVG_MINUTES -> "Daily Avg"
    StatItem.STREAK -> "Days Streak"
    StatItem.WEEKS_STREAK -> "Weeks Streak"
    StatItem.MINUTES_TODAY -> "Min Today"
    StatItem.PAGES_TODAY -> "Pages Today"
    StatItem.THIS_MONTH -> "This Month"
    StatItem.THIS_WEEK -> "This Week"
    StatItem.THIS_YEAR -> "This Year"
    StatItem.ALL_TIME -> "All Time"
    StatItem.PAGES_PER_MINUTE -> "Pages / Min"
    StatItem.BOOKS_FINISHED -> "Books Finished"
}

fun StatItem.value(summary: ReadingStatsSummary): String = when (this) {
    StatItem.DAILY_AVG_MINUTES -> "${summary.avgMinutesLast7Days}min"
    StatItem.STREAK -> summary.streakDays.toString()
    StatItem.WEEKS_STREAK -> summary.weeksStreak.toString()
    StatItem.MINUTES_TODAY -> summary.minutesToday.toString()
    StatItem.PAGES_TODAY -> summary.pagesToday.toString()
    StatItem.THIS_MONTH -> "${formatDurationLabel(summary.minutesThisMonth)} · ${summary.pagesThisMonth} pages"
    StatItem.THIS_WEEK -> "${formatDurationLabel(summary.minutesThisWeek)} · ${summary.pagesThisWeek} pages"
    StatItem.THIS_YEAR -> "${formatDurationLabel(summary.minutesThisYear)} · ${summary.pagesThisYear} pages"
    StatItem.ALL_TIME -> "${formatDurationLabel(summary.minutesAllTime)} · ${summary.pagesAllTime} pages"
    StatItem.PAGES_PER_MINUTE -> summary.pagesPerMinute?.let { String.format(java.util.Locale.ROOT, "%.1f", it) } ?: "—"
    StatItem.BOOKS_FINISHED -> summary.booksFinished?.toString() ?: "—"
}
