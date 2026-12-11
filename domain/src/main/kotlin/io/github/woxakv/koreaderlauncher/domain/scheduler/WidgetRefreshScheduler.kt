package io.github.woxakv.koreaderlauncher.domain.scheduler

interface WidgetRefreshScheduler {
    fun schedulePeriodicRefresh()
    fun requestImmediateRefresh()

    /** Only the Word of the day widgets, for a change that no other widget shows. */
    fun refreshWordOfTheDay()
}
