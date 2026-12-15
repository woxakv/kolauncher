package io.github.woxakv.koreaderlauncher.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.app.OpenBookActivity
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap

/**
 * The activity a tap on a Library widget starts. [settingsActivity] is that kind of widget's
 * configuration activity, opened for [appWidgetId].
 */
internal fun libraryTapIntent(
    context: Context,
    tap: WidgetTap,
    appWidgetId: Int,
    settingsActivity: Class<out Activity>,
): Intent = when (tap) {
    is WidgetTap.OpenBook -> OpenBookActivity.libraryBookIntent(context, tap)
    // Both folders are granted on the same page.
    is WidgetTap.OpenStack -> MainActivity.libraryStackIntent(context, tap.by.name, tap.key)
    is WidgetTap.OpenAccess -> MainActivity.readingSourcesIntent(context)
    WidgetTap.OpenSettings -> Intent(context, settingsActivity)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        // Extras alone don't make PendingIntents distinct, so each widget has its own data.
        .setData(Uri.fromParts("widget-settings", appWidgetId.toString(), null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}
