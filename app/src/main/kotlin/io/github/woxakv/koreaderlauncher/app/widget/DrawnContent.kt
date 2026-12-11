package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context

/**
 * What each widget last drew, as a string that differs whenever the picture would. A refresh redraws
 * only a widget whose content differs, so that an e-ink screen doesn't flash for nothing. Written by
 * the widget's own composition, so it counts every drawing, not only those a refresh asked for.
 *
 * Not kept in the widget's Glance state, where writing it would itself redraw.
 */
class DrawnContent(context: Context) {
    private val preferences = context.getSharedPreferences("drawn_widgets", Context.MODE_PRIVATE)

    fun differs(appWidgetId: Int, content: String): Boolean =
        preferences.getString(appWidgetId.toString(), null) != content

    fun record(appWidgetId: Int, content: String) {
        preferences.edit().putString(appWidgetId.toString(), content).apply()
    }

    fun forget(appWidgetId: Int) {
        preferences.edit().remove(appWidgetId.toString()).apply()
    }
}
