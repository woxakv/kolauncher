package io.github.woxakv.koreaderlauncher.domain.scheduler

interface WidgetRefreshScheduler {
    fun schedulePeriodicRefresh()
    fun requestImmediateRefresh()

    /** Only the Word of the day widgets, for a change that no other widget shows. */
    fun refreshWordOfTheDay()

    /**
     * Indexes the Library in the background, with or without a Library widget placed. Asking again
     * doesn't restart or queue behind a scan under way.
     */
    fun requestLibraryScan()
}
