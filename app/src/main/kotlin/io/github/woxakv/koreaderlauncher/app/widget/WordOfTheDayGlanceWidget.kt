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
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDay
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDayTap
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import io.github.woxakv.koreaderlauncher.presentation.widget.WordOfTheDayWidgetContent

private val REFRESH_COUNT_KEY = intPreferencesKey("word_of_the_day_refresh_count")

class WordOfTheDayGlanceWidget(
    private val getWordOfTheDay: GetWordOfTheDayUseCase,
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = load()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val drawn = DrawnContent(context)
        provideReadingContent(context, ReadingWidgetKind.WORD_OF_THE_DAY) { dark, _ ->
            // update() does not run provideGlance again while a session lives, so the word is
            // re-read inside the composition each time refresh() bumps the count.
            val refreshCount = currentState(REFRESH_COUNT_KEY)
            val shown by produceState(initial, refreshCount) { load()?.let { value = it } }
            shown?.let {
                val content = wordOfTheDayContent(dark, it)
                LaunchedEffect(content) { drawn.record(appWidgetId, content) }
                WordOfTheDayWidgetContent(it, dark, actionStartActivity(tapIntent(context, it.tap)))
            }
        }
    }

    /** Redraws only if what the widget would show differs from what it last drew. */
    suspend fun refresh(context: Context, id: GlanceId) {
        val word = load() ?: return
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val content = wordOfTheDayContent(readingWidgetDark(context), word)
        if (!DrawnContent(context).differs(appWidgetId, content)) return
        updateAppWidgetState(context, id) { prefs ->
            prefs[REFRESH_COUNT_KEY] = (prefs[REFRESH_COUNT_KEY] ?: 0) + 1
        }
        update(context, id)
    }

    /** Null on an unexpected failure, which leaves whatever the widget already shows. */
    private suspend fun load(): WordOfTheDay? = runCatching { getWordOfTheDay() }
        .onFailure { Log.w("WordOfTheDayWidget", "Could not read the word of the day", it) }
        .getOrNull()

    private fun tapIntent(context: Context, tap: WordOfTheDayTap): Intent = when (tap) {
        is WordOfTheDayTap.OpenWord -> MainActivity.vocabularyIntent(context, tap.word)
        WordOfTheDayTap.OpenVocabulary -> MainActivity.vocabularyIntent(context)
        WordOfTheDayTap.OpenKoreaderAccess -> MainActivity.readingSourcesIntent(context)
    }
}

/** Differs whenever a Word of the day widget's picture would; see [DrawnContent]. */
internal fun wordOfTheDayContent(dark: Boolean, word: WordOfTheDay): String = "$dark|${WidgetPaperInk.signature}|$word"
