package io.github.woxakv.koreaderlauncher.presentation.widget

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.ContextSentence
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.WordOfTheDay
import io.github.woxakv.koreaderlauncher.presentation.R

// From this size up, the context sentence and the book title join the word and its definition.
private val LARGE_MIN_WIDTH = 180.dp
private val LARGE_MIN_HEIGHT = 150.dp

// Approximate heights in dp, at font scale 1, used to fit whole definition lines into the widget.
private const val TEXT_LINE = 18f
private const val WORD_LINE = 26f
private const val BOOK_LINE = 17f
private const val PLATE_SPACING = 7f
private const val OUTER_PADDING = 8f

private const val CONTEXT_MAX_LINES = 3

/** The plate drawable carries the see-through alpha, so its tint has none of its own. */
private const val OPAQUE = 0xFF000000.toInt()

/** Longer lead-ins are cut, so that truncating the end can't push the word itself out of view. */
private const val CONTEXT_MAX_LEAD = 60

/** Draws [shown]; [onClick] is its tap target. Both text and plates follow [dark]. */
@Composable
fun WordOfTheDayWidgetContent(shown: WordOfTheDay, dark: Boolean, onClick: Action) {
    val context = LocalContext.current
    val views = RemoteViews(context.packageName, R.layout.word_of_the_day)
    views.render(shown, dark, LocalSize.current, context.resources.configuration.fontScale)
    Box(modifier = GlanceModifier.fillMaxSize().clickable(onClick)) {
        AndroidRemoteViews(views)
    }
}

private fun RemoteViews.render(shown: WordOfTheDay, dark: Boolean, size: DpSize, fontScale: Float) {
    fun text(id: Int, value: CharSequence?, maxLines: Int = 1) {
        setViewVisibility(id, if (value == null) View.GONE else View.VISIBLE)
        if (value == null) return
        setTextViewText(id, value)
        setInt(id, "setMaxLines", maxLines)
        val colours = widgetColours(dark)
        setTextColor(id, colours.text)
        // The plate is the Paper, tinted where Android allows it (12+); before that it stays white or black.
        setInt(id, "setBackgroundResource", R.drawable.reading_widget_plate_light)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(colours.plate or OPAQUE))
        } else {
            val plate = if (dark) R.drawable.reading_widget_plate_dark else R.drawable.reading_widget_plate_light
            setInt(id, "setBackgroundResource", plate)
            setTextColor(id, if (dark) Color.WHITE else Color.BLACK)
        }
    }

    when (shown) {
        is WordOfTheDay.Empty -> {
            text(R.id.word_of_the_day_word, null)
            text(R.id.word_of_the_day_definition, shown.message, maxLines = 3)
            text(R.id.word_of_the_day_context, null)
            text(R.id.word_of_the_day_book, null)
        }
        is WordOfTheDay.Word -> {
            val large = size.width >= LARGE_MIN_WIDTH && size.height >= LARGE_MIN_HEIGHT
            val sentence = shown.context.takeIf { large }
            val book = shown.bookTitle.takeIf { large }

            var others = WORD_LINE
            var plates = 2
            if (sentence != null) {
                others += CONTEXT_MAX_LINES * TEXT_LINE
                plates++
            }
            if (book != null) {
                others += BOOK_LINE
                plates++
            }
            val free = size.height.value - OUTER_PADDING - plates * PLATE_SPACING - others * fontScale
            val definitionLines = (free / (TEXT_LINE * fontScale)).toInt().coerceAtLeast(1)

            text(R.id.word_of_the_day_word, shown.word)
            text(R.id.word_of_the_day_definition, shown.definition, definitionLines)
            text(R.id.word_of_the_day_context, sentence?.withBoldWord(), CONTEXT_MAX_LINES)
            text(R.id.word_of_the_day_book, book)
        }
    }
}

private fun ContextSentence.withBoldWord(): CharSequence {
    val lead = if (before.length <= CONTEXT_MAX_LEAD) {
        before
    } else {
        "..." + before.takeLast(CONTEXT_MAX_LEAD).substringAfter(' ')
    }
    return SpannableStringBuilder(lead).apply {
        append(word, StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        append(after)
    }
}
