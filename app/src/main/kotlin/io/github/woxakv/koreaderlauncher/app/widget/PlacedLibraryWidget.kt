package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager

/** The placed widgets of the kind [widget] draws. */
abstract class PlacedLibraryWidget(
    private val context: Context,
    private val widget: () -> LibraryGlanceWidget<*, *, *>,
) : LibraryWidget {

    private suspend fun placed() = GlanceAppWidgetManager(context).getGlanceIds(widget().javaClass)

    override suspend fun isPlaced(): Boolean = placed().isNotEmpty()

    override suspend fun redrawChanged() {
        val ids = placed()
        if (ids.isEmpty()) return
        val manager = GlanceAppWidgetManager(context)
        val drawn = DrawnContent(context)
        val dark = readingWidgetDark(context)
        val accent = readingWidgetAccent(context)
        val glanceWidget = widget()
        ids.forEach { id ->
            val signature = glanceWidget.currentSignature(context, id, dark, accent)
            if (drawn.differs(manager.getAppWidgetId(id), signature)) glanceWidget.update(context, id)
        }
    }
}
