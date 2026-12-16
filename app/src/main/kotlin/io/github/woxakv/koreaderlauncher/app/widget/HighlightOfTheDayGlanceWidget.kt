package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.app.OpenBookActivity
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.highlights.HighlightOfTheDay
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import io.github.woxakv.koreaderlauncher.presentation.widget.HighlightOfTheDayWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk

private val REFRESH_COUNT_KEY = intPreferencesKey("highlight_of_the_day_refresh_count")

class HighlightOfTheDayGlanceWidget(
    private val getHighlightOfTheDay: GetHighlightOfTheDayUseCase,
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = load()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val drawn = DrawnContent(context)
        provideReadingContent(context, ReadingWidgetKind.HIGHLIGHT_OF_THE_DAY) { dark, _ ->
            // update() does not run provideGlance again while a session lives, so the highlight is
            // re-read inside the composition each time refresh() bumps the count.
            val refreshCount = currentState(REFRESH_COUNT_KEY)
            val shown by produceState(initial, refreshCount) { load()?.let { value = it } }
            shown?.let {
                val content = highlightOfTheDayContent(dark, it)
                LaunchedEffect(content) { drawn.record(appWidgetId, content) }
                HighlightOfTheDayWidgetContent(it, dark, actionStartActivity(tapIntent(context, it.tap)))
            }
        }
    }

    /** Redraws only if what the widget would show differs from what it last drew. */
    suspend fun refresh(context: Context, id: GlanceId) {
        val highlight = load() ?: return
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val content = highlightOfTheDayContent(readingWidgetDark(context), highlight)
        if (!DrawnContent(context).differs(appWidgetId, content)) return
        updateAppWidgetState(context, id) { prefs ->
            prefs[REFRESH_COUNT_KEY] = (prefs[REFRESH_COUNT_KEY] ?: 0) + 1
        }
        update(context, id)
    }

    /** Null on an unexpected failure, which leaves whatever the widget already shows. */
    private suspend fun load(): HighlightOfTheDay? = runCatching { getHighlightOfTheDay() }
        .onFailure { Log.w("HighlightOfTheDayWidget", "Could not read the highlight of the day", it) }
        .getOrNull()

    private fun tapIntent(context: Context, tap: WidgetTap): Intent = when (tap) {
        is WidgetTap.OpenBook -> OpenBookActivity.libraryBookIntent(context, tap)
        // Both folders are granted on the same page.
        is WidgetTap.OpenAccess, is WidgetTap.OpenStack, WidgetTap.OpenSettings -> MainActivity.readingSourcesIntent(context)
    }
}

/** Differs whenever a Highlight of the day widget's picture would; see [DrawnContent]. */
internal fun highlightOfTheDayContent(dark: Boolean, highlight: HighlightOfTheDay): String = "$dark|${WidgetPaperInk.signature}|$highlight"
