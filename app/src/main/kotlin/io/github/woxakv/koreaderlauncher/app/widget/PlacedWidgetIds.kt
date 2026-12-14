package io.github.woxakv.koreaderlauncher.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager

/**
 * The placed widgets drawn by [receiver], by the system's own record of them.
 *
 * `GlanceAppWidgetManager.getGlanceIds` is not used: until it has seen a widget of each kind it makes an
 * instance of every receiver in the app to ask what it draws, and those instances are not injected by Hilt,
 * so the first receiver that reads an injected field throws. Nothing in a worker could get past it while no
 * widget of that kind was placed.
 */
internal fun placedGlanceIds(context: Context, receiver: Class<*>): List<GlanceId> {
    val manager = GlanceAppWidgetManager(context)
    return AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, receiver))
        .map { manager.getGlanceIdBy(it) }
}
