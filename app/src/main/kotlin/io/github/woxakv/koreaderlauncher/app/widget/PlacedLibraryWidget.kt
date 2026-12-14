package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager

/** The placed widgets of the kind [widget] draws. */
abstract class PlacedLibraryWidget(
    private val context: Context,
    private val receiver: Class<*>,
    private val widget: () -> LibraryGlanceWidget<*, *, *>,
) : LibraryWidget {

    private fun placed() = placedGlanceIds(context, receiver)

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
