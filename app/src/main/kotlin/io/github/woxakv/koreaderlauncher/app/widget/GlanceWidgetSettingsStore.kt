package io.github.woxakv.koreaderlauncher.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import javax.inject.Inject

/** The settings of this app's placed Reading widgets, as their Glance state keeps them. */
class GlanceWidgetSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetSettingsStore {

    override suspend fun read(widget: HostedWidget): Map<String, Any> {
        if (widget.provider.packageName != context.packageName) return emptyMap()
        // One that can't be read (its widget is no longer bound) must not stop the whole export.
        val state: Preferences = runCatching {
            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(widget.appWidgetId)
            getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
        }.onFailure { Log.w("WidgetSettingsStore", "Could not read a widget's settings", it) }
            .getOrNull() ?: return emptyMap()
        return state.asMap()
            .map { (key, value) -> key.name to value }
            // A count of redraws asked for, not a setting.
            .filterNot { (name, _) -> name.endsWith("_refresh_count") }
            .filter { (_, value) -> value is String || value is Int || value is Boolean }
            .toMap()
    }

    override suspend fun write(widget: HostedWidget, settings: Map<String, Any>) {
        if (widget.provider.packageName != context.packageName) return
        try {
            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(widget.appWidgetId)
            updateAppWidgetState(context, glanceId) { state ->
                settings.forEach { (name, value) ->
                    when (value) {
                        is String -> state[stringPreferencesKey(name)] = value
                        is Int -> state[intPreferencesKey(name)] = value
                        is Boolean -> state[booleanPreferencesKey(name)] = value
                    }
                }
            }
            redraw(widget)
        } catch (failure: Exception) {
            Log.w("WidgetSettingsStore", "Could not restore a widget's settings", failure)
            throw failure
        }
    }

    /**
     * Asks the widget's receiver to redraw. It is never built here: its dependencies are only there
     * when the system creates it.
     */
    private fun redraw(widget: HostedWidget) {
        context.sendBroadcast(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .setComponent(ComponentName(widget.provider.packageName, widget.provider.className))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widget.appWidgetId)),
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetSettingsStoreModule {
    @Binds
    abstract fun bindWidgetSettingsStore(store: GlanceWidgetSettingsStore): WidgetSettingsStore
}
