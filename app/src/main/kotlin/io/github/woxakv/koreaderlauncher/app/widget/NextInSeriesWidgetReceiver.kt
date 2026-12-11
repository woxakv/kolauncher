package io.github.woxakv.koreaderlauncher.app.widget

import androidx.glance.appwidget.GlanceAppWidget
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.GetNextInSeriesUseCase
import javax.inject.Inject

@AndroidEntryPoint
class NextInSeriesWidgetReceiver : LibraryWidgetReceiver() {

    @Inject
    lateinit var getNextInSeries: GetNextInSeriesUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = NextInSeriesGlanceWidget(getNextInSeries)
}
