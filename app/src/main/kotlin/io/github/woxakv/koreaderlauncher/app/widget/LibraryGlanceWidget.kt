package io.github.woxakv.koreaderlauncher.app.widget

import android.content.res.Resources
import java.util.Locale
import io.github.woxakv.koreaderlauncher.domain.library.Notice
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetText
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.graphics.Typeface
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.res.Configuration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.LocalSize
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetTextScale
import kotlin.math.roundToInt
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import io.github.woxakv.koreaderlauncher.presentation.widget.CoverSize
import io.github.woxakv.koreaderlauncher.presentation.widget.coverSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * A widget that shows the Library: with settings [S] of its own it shows a view [V] of the books,
 * drawn as [U], which holds the bitmaps.
 */
abstract class LibraryGlanceWidget<S : Any, V : Any, U : Any> : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    /** Which Reading widget this is, for the text roles it shows. */
    protected abstract val kind: ReadingWidgetKind

    /** This kind of widget's configuration activity. */
    protected abstract val settingsActivity: Class<out Activity>

    protected abstract fun settingsFrom(state: Preferences): S

    /** The books the placed widget [appWidgetId] shows, as they change. */
    protected abstract fun views(settings: S, appWidgetId: Int): Flow<V>

    /** The view that only says [message]. */
    protected abstract fun emptyView(message: LibraryMessage): V

    /** How many cover bitmaps a widget with [settings] holds at most. */
    protected abstract fun coverCount(settings: S): Int

    /**
     * How large to draw the tags on the covers, 0 to 1, so that they are never bigger than the book name next to
     * them (see tagScaleFor). [size] is the widget's size; [fontScale] the system's and [textScale] the Reading text size.
     */
    protected open fun tagScale(settings: S, size: DpSize, textScale: Float, fontScale: Float): Float = 1f

    /** [accent] is the resolved 0xRRGGBB accent for the current theme, or null. */
    protected abstract fun toUi(resources: Resources, view: V, size: CoverSize, dark: Boolean, accent: Int?): U

    /** Differs whenever the picture would; see [DrawnContent]. */
    protected abstract fun signature(settings: S, dark: Boolean, accent: Int?, view: V): String

    @Composable
    protected abstract fun Content(ui: U, settings: S, dark: Boolean, onTap: (WidgetTap) -> Action)

    /** The [signature] of what the placed widget [id] would draw now. */
    suspend fun currentSignature(context: Context, id: GlanceId, dark: Boolean, accent: Int?): String {
        val settings = storedSettings(context, id)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        return signature(settings, dark, accent, views(settings, appWidgetId).first())
    }

    private suspend fun storedSettings(context: Context, id: GlanceId): S {
        val state: Preferences = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        return settingsFrom(state)
    }

    /**
     * The books and this widget's settings are state of the composition: `update()` doesn't run this
     * again while a Glance session is alive. The first value is loaded beforehand only so that the
     * widget never draws a blank frame.
     */
    final override suspend fun provideGlance(context: Context, id: GlanceId) {
        val storedSettings = storedSettings(context, id)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialText = readingWidgetText(context, id, kind)
        val initialTextScale = readingWidgetTextScale(context) * initialText.factor(TextRole.CAPTION)
        val initialTypeface = initialText.typeface(TextRole.CAPTION)
        val initialTag = tagScaleOf(context, storedSettings, optionsSize(context, appWidgetId), initialTextScale)
        val initial = drawings(
            context, appWidgetId, storedSettings, readingWidgetDark(context), readingWidgetAccent(context), initialTag,
            initialTypeface, null,
        )
            .catch {
                val view = emptyView(LibraryMessage(Notice.LibraryUnreadable))
                emit(Drawing(view, false, null, initialTag, initialTypeface, toUi(context.resources, view, screenCoverSize(context, storedSettings), false, null)))
            }
            .first()
        val initialLanguage = Locale.getDefault()
        val drawn = DrawnContent(context)

        provideReadingContent(context, kind) { dark, accent ->
            val settings = settingsFrom(currentState<Preferences>())
            val text = LocalWidgetText.current
            val textScale = LocalWidgetTextScale.current * text.factor(TextRole.CAPTION)
            val typeface = text.typeface(TextRole.CAPTION)
            val tag = tagScaleOf(context, settings, LocalSize.current, textScale)
            val drawing by remember(settings, dark, accent, tag, typeface) {
                val loaded = initial.takeIf {
                    Locale.getDefault() == initialLanguage && settings == storedSettings && dark == it.dark && accent == it.accent && tag == it.tag && typeface == it.typeface
                }
                // A failed read keeps what is already shown.
                drawings(context, appWidgetId, settings, dark, accent, tag, typeface, loaded).catch { }
            }.collectAsState(initial)
            val signature = signature(settings, dark, accent, drawing.view)
            LaunchedEffect(signature) { drawn.record(appWidgetId, signature) }
            Content(drawing.ui, settings, dark) { tap ->
                actionStartActivity(libraryTapIntent(context, tap, appWidgetId, settingsActivity))
            }
        }
    }

    /** [tagScale] for a widget of [size], rounded so that a hair's difference in size does not remake the bitmaps. */
    private fun tagScaleOf(context: Context, settings: S, size: DpSize, textScale: Float): Float {
        val raw = tagScale(settings, size, textScale, context.resources.configuration.fontScale)
        return (raw * 20).roundToInt() / 20f
    }

    /** The size the host last told the widget it has, for the orientation now; used before there is a composition. */
    private fun optionsSize(context: Context, appWidgetId: Int): DpSize {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return DpSize(width.dp, height.dp)
    }

    private fun screenCoverSize(context: Context, settings: S): CoverSize {
        val screen = context.resources.displayMetrics
        return coverSize(screen.widthPixels, screen.heightPixels, coverCount(settings), screen.density)
    }

    /**
     * What this widget draws, as the books change. For the view already [loaded] it gives that same
     * object back, so that starting to collect redraws nothing.
     */
    private fun drawings(
        context: Context,
        appWidgetId: Int,
        settings: S,
        dark: Boolean,
        accent: Int?,
        tag: Float,
        typeface: Typeface?,
        loaded: Drawing<V, U>?,
    ): Flow<Drawing<V, U>> {
        val size = screenCoverSize(context, settings).copy(tagScale = tag, typeface = typeface)
        return views(settings, appWidgetId)
            .map { view -> if (view == loaded?.view) loaded else Drawing(view, dark, accent, tag, typeface, toUi(context.resources, view, size, dark, accent)) }
            .flowOn(Dispatchers.IO)
    }

    /** A view with the bitmaps made for it. */
    private class Drawing<V, U>(
        val view: V,
        val dark: Boolean,
        val accent: Int?,
        val tag: Float,
        val typeface: Typeface?,
        val ui: U,
    )
}
