package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import javax.inject.Inject

@AndroidEntryPoint
class WordOfTheDayWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var getWordOfTheDay: GetWordOfTheDayUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = WordOfTheDayGlanceWidget(getWordOfTheDay)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val drawn = DrawnContent(context)
        appWidgetIds.forEach(drawn::forget)
    }
}
