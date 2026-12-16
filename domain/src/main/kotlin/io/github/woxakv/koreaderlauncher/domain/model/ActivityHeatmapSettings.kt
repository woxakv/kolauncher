package io.github.woxakv.koreaderlauncher.domain.model

/** How far back one Reading activity heatmap goes, in whole weeks ending this week. */
enum class ActivityRange(val weeks: Int) {
    ONE_MONTH(4),
    THREE_MONTHS(13),
    SIX_MONTHS(26),
    TWELVE_MONTHS(52),
    ;

    val days: Int get() = weeks * 7
}

/** What one Reading activity heatmap shades its days by. */
enum class ActivityMetric {
    PAGES_READ,
    TIME_READ,
    ;

    fun valueOf(day: DailyReadingStat): Int = when (this) {
        PAGES_READ -> day.pagesRead
        TIME_READ -> day.minutesRead
    }
}

/** One Reading activity heatmap's own settings. The defaults are what a widget nobody configured shows. */
data class ActivityHeatmapSettings(
    val range: ActivityRange = ActivityRange.SIX_MONTHS,
    val metric: ActivityMetric = ActivityMetric.PAGES_READ,
)
