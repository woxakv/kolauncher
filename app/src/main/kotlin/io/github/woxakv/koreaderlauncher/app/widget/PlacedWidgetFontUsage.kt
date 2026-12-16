package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.page.launcherWidgetsUsing
import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.R
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontWidgetUsage
import javax.inject.Inject

/** The placed Reading and Launcher widgets whose own Advanced Appearance picks a font. */
class PlacedWidgetFontUsage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pages: PageLayoutRepository,
) : FontWidgetUsage {

    override suspend fun widgetsUsing(id: String): List<String> {
        val manager = GlanceAppWidgetManager(context)
        val font = FontRef.Added(id)
        val launcherWidgets = pages.layout.first().launcherWidgetsUsing(id).map { (widget, page) ->
            val name = if (widget is LauncherWidget.Clock) R.string.font_place_clock else R.string.font_place_app_list
            context.getString(name, page.name)
        }
        return launcherWidgets + kinds.flatMap { (widget, label) ->
            manager.getGlanceIds(widget)
                .filter { glanceId ->
                    val state: Preferences = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
                    font in state.toTextOverrides().fonts.values
                }
                .map { context.getString(R.string.font_place_widget, context.getString(label)) }
        }
    }

    private val kinds: List<Pair<Class<out GlanceAppWidget>, Int>> = listOf(
        CurrentlyReadingGlanceWidget::class.java to R.string.widget_currently_reading_label,
        HighlightOfTheDayGlanceWidget::class.java to R.string.widget_highlight_of_the_day_label,
        WordOfTheDayGlanceWidget::class.java to R.string.widget_word_of_the_day_label,
        StatsGlanceWidget::class.java to R.string.widget_stats_label,
        BookshelfGlanceWidget::class.java to R.string.widget_bookshelf_label,
        NextInSeriesGlanceWidget::class.java to R.string.widget_next_in_series_label,
        CalendarGridGraphGlanceWidget::class.java to R.string.widget_calendar_grid_graph_label,
        CurrentCoverGlanceWidget::class.java to R.string.widget_current_cover_label,
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FontWidgetUsageModule {
    @Binds
    abstract fun bindFontWidgetUsage(usage: PlacedWidgetFontUsage): FontWidgetUsage
}
