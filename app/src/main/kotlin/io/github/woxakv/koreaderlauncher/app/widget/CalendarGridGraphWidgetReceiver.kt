package io.github.woxakv.koreaderlauncher.app.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import javax.inject.Inject

@AndroidEntryPoint
class CalendarGridGraphWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var getDailyReadingStats: GetDailyReadingStatsUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = CalendarGridGraphGlanceWidget(getDailyReadingStats)
}
