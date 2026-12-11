package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val TARGET_SET_KEY = ActionParameters.Key<Int>("bookshelfSet")

/**
 * Which set of books each placed Bookshelf shows, by app widget id. Held in memory only, so that a
 * Bookshelf starts at its first set whenever the app process starts, and [reset] on every refresh.
 * Every widget has a set of its own. The use case holds a set within what the Library has, and a set it moved is stored again when drawn.
 */
object BookshelfSets {
    private val sets = MutableStateFlow<Map<Int, Int>>(emptyMap())

    /** The set number the widget [appWidgetId] asks for, from 0, as it changes; null until one is asked for, so that the shelf picks its first set. */
    fun of(appWidgetId: Int): Flow<Int?> = sets.map { it[appWidgetId] }.distinctUntilChanged()

    fun show(appWidgetId: Int, set: Int) {
        sets.value = sets.value + (appWidgetId to set)
    }

    /** Every Bookshelf goes back to the set it first shows. */
    fun reset() {
        sets.value = emptyMap()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BookshelfSetEntryPoint {
    fun getBookshelf(): GetBookshelfUseCase
}

/** The tap on a Bookshelf's previous or next arrow: shows the set number [TARGET_SET_KEY]. */
class BookshelfSetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val set = parameters[TARGET_SET_KEY] ?: return
        BookshelfSets.show(GlanceAppWidgetManager(context).getAppWidgetId(glanceId), set)
        // A widget without a live Glance session only shows the new set if it is asked to.
        val entryPoint = EntryPointAccessors.fromApplication(context, BookshelfSetEntryPoint::class.java)
        BookshelfGlanceWidget(entryPoint.getBookshelf()).update(context, glanceId)
    }
}
