package io.github.woxakv.koreaderlauncher.presentation.widget

import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.compose.ui.graphics.Color
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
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

private const val CONTEXT_MAX_LINES = 3

/** Longer lead-ins are cut, so that truncating the end can't push the word itself out of view. */
private const val CONTEXT_MAX_LEAD = 60

/** Draws [shown]; [onClick] is its tap target. The text follows [dark]. */
@Composable
fun WordOfTheDayWidgetContent(shown: WordOfTheDay, dark: Boolean, onClick: Action) {
    val look = LocalWidgetText.current
    if (look.typefaces.isNotEmpty()) {
        WordOfTheDayInCustomFont(shown, dark, onClick)
        return
    }
    val context = LocalContext.current
    val views = RemoteViews(context.packageName, R.layout.word_of_the_day)
    val scale = LocalWidgetTextScale.current
    views.render(shown, context.resources, dark, LocalSize.current, context.resources.configuration.fontScale * scale, scale, look, LocalWidgetSpacing.current, context.resources.displayMetrics.density)
    Box(modifier = GlanceModifier.fillMaxSize().clickable(onClick)) {
        AndroidRemoteViews(views)
    }
}

private fun RemoteViews.render(
    shown: WordOfTheDay,
    resources: Resources,
    dark: Boolean,
    size: DpSize,
    fontScale: Float,
    textScale: Float,
    look: WidgetTextLook,
    spacing: WidgetSpacingLook,
    density: Float,
) {
    // External spacing is the padding inside the box; Gap is the space above each line after the first.
    fun px(dp: Int) = (dp * density).roundToInt()
    setViewPadding(R.id.word_of_the_day_root, px(spacing.externalHorizontalDp), px(spacing.externalVerticalDp), px(spacing.externalHorizontalDp), px(spacing.externalVerticalDp))
    var first = true
    fun gapAbove(id: Int) {
        setViewPadding(id, 0, if (first) 0 else px(spacing.gapDp), 0, 0)
        first = false
    }
    // The layout holds the design sizes; the Reading text size scales them.
    for ((id, sp) in listOf(
        R.id.word_of_the_day_word to 18f * look.factor(TextRole.QUOTE),
        R.id.word_of_the_day_definition to 13f * look.factor(TextRole.BODY),
        R.id.word_of_the_day_context to 13f * look.factor(TextRole.BODY),
        R.id.word_of_the_day_book to 12f * look.factor(TextRole.CAPTION),
    )) setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * textScale)

    fun text(id: Int, value: CharSequence?, maxLines: Int = 1) {
        setViewVisibility(id, if (value == null) View.GONE else View.VISIBLE)
        if (value == null) return
        gapAbove(id)
        setTextViewText(id, value)
        setInt(id, "setMaxLines", maxLines)
        setTextColor(id, widgetColours(dark).text)
    }

    when (shown) {
        is WordOfTheDay.Empty -> {
            text(R.id.word_of_the_day_word, null)
            text(R.id.word_of_the_day_definition, shown.message.text(resources), maxLines = 3)
            text(R.id.word_of_the_day_context, null)
            text(R.id.word_of_the_day_book, null)
        }
        is WordOfTheDay.Word -> {
            val large = size.width >= LARGE_MIN_WIDTH && size.height >= LARGE_MIN_HEIGHT
            val sentence = shown.context.takeIf { large }
            val book = shown.bookTitle.takeIf { large }

            val definitionLines = definitionLines(size, fontScale, look, sentence != null, book != null, spacing)

            text(R.id.word_of_the_day_word, shown.word)
            text(R.id.word_of_the_day_definition, shown.definition, definitionLines)
            text(R.id.word_of_the_day_context, sentence?.withBoldWord(), CONTEXT_MAX_LINES)
            text(R.id.word_of_the_day_book, book)
        }
    }
}

/** How many lines of the definition fit, beside the word and, when shown, the sentence and the book. */
private fun definitionLines(size: DpSize, fontScale: Float, look: WidgetTextLook, context: Boolean, book: Boolean, spacing: WidgetSpacingLook): Int {
    val textLine = TEXT_LINE * look.factor(TextRole.BODY)
    var others = WORD_LINE * look.factor(TextRole.QUOTE)
    var plates = 2
    if (context) {
        others += CONTEXT_MAX_LINES * textLine
        plates++
    }
    if (book) {
        others += BOOK_LINE * look.factor(TextRole.CAPTION)
        plates++
    }
    // One gap above every line after the first.
    val free = size.height.value - 2 * spacing.externalVerticalDp - (plates - 1) * spacing.gapDp - others * fontScale
    return kotlin.math.round(free / (textLine * fontScale)).toInt().coerceAtLeast(1)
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

/**
 * The same text as the RemoteViews layout, as Glance text in the Custom font (drawn as images; see
 * [WidgetText]). It has the layout's sizes, spacing and bold word.
 */
@Composable
private fun WordOfTheDayInCustomFont(shown: WordOfTheDay, dark: Boolean, onClick: Action) {
    val look = LocalWidgetText.current
    val size = LocalSize.current
    val resources = LocalContext.current.resources
    val fontScale = resources.configuration.fontScale * LocalWidgetTextScale.current
    val colour = ColorProvider(Color(widgetColours(dark).text))
    val spacing = LocalWidgetSpacing.current
    val room = size.width - (spacing.externalHorizontalDp * 2).dp
    var first = true
    @Composable
    fun line(text: CharSequence, sp: Int, lines: Int, role: TextRole, weight: FontWeight = FontWeight.Normal) {
        // A column of its own: the gap above it is a spacer, and the text is not squeezed by padding.
        Column {
            if (!first) Spacer(GlanceModifier.height(spacing.gapDp.dp))
            WidgetText(
                text = text,
                role = role,
                style = TextStyle(color = colour, fontSize = widgetSp(sp), fontWeight = weight),
                maxLines = lines,
                maxWidth = room,
            )
        }
        first = false
    }
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .padding(horizontal = spacing.externalHorizontalDp.dp, vertical = spacing.externalVerticalDp.dp)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (shown) {
            is WordOfTheDay.Empty -> line(shown.message.text(resources), 13, 3, TextRole.BODY)
            is WordOfTheDay.Word -> {
                val large = size.width >= LARGE_MIN_WIDTH && size.height >= LARGE_MIN_HEIGHT
                val definitionLines = definitionLines(size, fontScale, look, context = large, book = large, spacing = spacing)
                line(shown.word, 18, 1, TextRole.QUOTE, FontWeight.Bold)
                line(shown.definition, 13, definitionLines, TextRole.BODY)
                if (large) {
                    shown.context?.let { line(it.withBoldWord(), 13, CONTEXT_MAX_LINES, TextRole.BODY) }
                    shown.bookTitle?.let { line(it, 12, 1, TextRole.CAPTION) }
                }
            }
        }
    }
}
