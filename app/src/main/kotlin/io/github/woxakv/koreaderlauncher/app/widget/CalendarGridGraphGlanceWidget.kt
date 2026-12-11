package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_GAP_HORIZONTAL_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_GAP_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_CELL_SIZE_PX
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_DAYS
import io.github.woxakv.koreaderlauncher.presentation.widget.CalendarGridGraphWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.assignBuckets
import io.github.woxakv.koreaderlauncher.presentation.widget.render
import java.time.LocalDate

/**
 * The concrete GlanceAppWidget lives in :app (not :presentation) because it
 * needs MainActivity's Stats Intent, and MainActivity lives here.
 */
class CalendarGridGraphGlanceWidget(
    private val getDailyReadingStats: GetDailyReadingStatsUseCase,
) : GlanceAppWidget() {

    // Single (the default) composes once for one nominal size and lets the
    // host stretch the result to fit - that stretch is what was distorting
    // the graph. Exact recomposes for the widget's real current size, so
    // LocalSize (read in CalendarGridGraphWidgetContent) reflects reality.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val buckets = runCatching {
            getDailyReadingStats(days = CALENDAR_GRID_GRAPH_DAYS).getOrNull().orEmpty()
        }
            .getOrNull()
            ?.let { stats -> assignBuckets(stats, CALENDAR_GRID_GRAPH_DAYS, today) }

        provideReadingContent(context) { dark, accent ->
            val heatmap = remember(dark, accent) {
                buckets?.let {
                    render(
                        it,
                        CALENDAR_GRID_GRAPH_DAYS,
                        today,
                        CALENDAR_GRID_GRAPH_CELL_SIZE_PX,
                        CALENDAR_GRID_GRAPH_CELL_GAP_PX,
                        CALENDAR_GRID_GRAPH_CELL_GAP_HORIZONTAL_PX,
                        dark,
                        accent,
                    )
                }
            }
            CalendarGridGraphWidgetContent(
                bitmap = heatmap,
                onClick = actionStartActivity(MainActivity.statsIntent(context)),
            )
        }
    }
}
