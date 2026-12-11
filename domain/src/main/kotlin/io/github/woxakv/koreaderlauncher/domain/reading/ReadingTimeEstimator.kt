package io.github.woxakv.koreaderlauncher.domain.reading

/**
 * Approximates remaining reading time from KOReader's own book-level
 * aggregates (total_read_time / total_read_pages), not exact parity with
 * KOReader's own displayed estimate (its precise averaging window is
 * unknown), just a reasonable projection from historical pace.
 *
 * With enough recent reading of the same book the pace of the last [RECENT_DAYS] days is used
 * instead, so a slow start no longer drags the estimate of a book that is now read faster.
 */
object ReadingTimeEstimator {

    /** How far back the recent pace looks. */
    const val RECENT_DAYS = 14

    /** Fewer distinct pages than this say too little about a pace, so the whole history is used. */
    const val MIN_RECENT_PAGES = 10

    fun estimateSecondsRemaining(
        totalPages: Int,
        currentPage: Int,
        totalReadTimeSeconds: Long,
        totalReadPages: Int,
        recentReadTimeSeconds: Long = 0,
        recentReadPages: Int = 0,
    ): Long? {
        if (totalReadPages <= 0) return null
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val recentUsable = recentReadPages >= MIN_RECENT_PAGES && recentReadTimeSeconds > 0
        val secondsPerPage = if (recentUsable) {
            recentReadTimeSeconds.toDouble() / recentReadPages
        } else {
            totalReadTimeSeconds.toDouble() / totalReadPages
        }
        return (remainingPages * secondsPerPage).toLong()
    }

    /** The longest finish worth showing; a book further off than this says nothing useful. */
    const val MAX_FINISH_DAYS = 365

    /**
     * Whole days until the book is finished at the recent habit: [remainingSeconds] of reading at the
     * average time spent per day over the last [RECENT_DAYS] days. Null without enough recent reading,
     * with nothing left to read, or when it is more than [MAX_FINISH_DAYS] away.
     */
    fun estimateDaysToFinish(
        remainingSeconds: Long?,
        recentReadTimeSeconds: Long,
        recentReadPages: Int,
    ): Int? {
        if (remainingSeconds == null || remainingSeconds <= 0) return null
        if (recentReadPages < MIN_RECENT_PAGES || recentReadTimeSeconds <= 0) return null
        val secondsPerDay = recentReadTimeSeconds.toDouble() / RECENT_DAYS
        val days = kotlin.math.ceil(remainingSeconds / secondsPerDay).toInt()
        return days.takeIf { it in 1..MAX_FINISH_DAYS }
    }
}
