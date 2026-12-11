package io.github.woxakv.koreaderlauncher.app.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import javax.inject.Inject

@AndroidEntryPoint
class StatsWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var getReadingStatsSummary: GetReadingStatsSummaryUseCase
    @Inject
    lateinit var getDailyReadingStats: GetDailyReadingStatsUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = StatsGlanceWidget(getReadingStatsSummary, getDailyReadingStats)
}
