package io.github.woxakv.koreaderlauncher.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import javax.inject.Inject

/** The receiver of a widget that shows the Library. */
abstract class LibraryWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var scheduler: WidgetUpdateScheduler

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // Sent when a widget is added: don't leave it empty until the next scheduled refresh.
        scheduler.requestImmediateRefresh()
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val drawn = DrawnContent(context)
        appWidgetIds.forEach(drawn::forget)
    }
}
