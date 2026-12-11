package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import javax.inject.Inject

@AndroidEntryPoint
class HighlightOfTheDayWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var getHighlightOfTheDay: GetHighlightOfTheDayUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = HighlightOfTheDayGlanceWidget(getHighlightOfTheDay)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val drawn = DrawnContent(context)
        appWidgetIds.forEach(drawn::forget)
    }
}
