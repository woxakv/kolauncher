package io.github.woxakv.koreaderlauncher.domain.model

/** How far back one Reading activity heatmap goes, in whole weeks ending this week. */
enum class ActivityRange(val label: String, val weeks: Int) {
    ONE_MONTH("1 month", 4),
    THREE_MONTHS("3 months", 13),
    SIX_MONTHS("6 months", 26),
    TWELVE_MONTHS("12 months", 52),
    ;

    val days: Int get() = weeks * 7
}

/** What one Reading activity heatmap shades its days by. */
enum class ActivityMetric(val label: String) {
    PAGES_READ("Pages read"),
    TIME_READ("Time read"),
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
