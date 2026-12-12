package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.compose.runtime.remember
import androidx.glance.LocalSize
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.presentation.widget.CALENDAR_GRID_GRAPH_DAYS
import io.github.woxakv.koreaderlauncher.presentation.widget.CalendarGridGraphWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.assignBuckets
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetTextScale
import io.github.woxakv.koreaderlauncher.presentation.widget.renderHeatmapFor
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
            // Drawn for the box the widget has (inside its padding), so a larger widget gets larger cells.
            val size = LocalSize.current
            val textScale = LocalWidgetTextScale.current
            val screen = context.resources.displayMetrics
            val heatmap = remember(dark, accent, size, textScale) {
                buckets?.let {
                    renderHeatmapFor(it, today, size, textScale, screen.density, screen.widthPixels, screen.heightPixels, dark, accent)
                }
            }
            CalendarGridGraphWidgetContent(
                bitmap = heatmap,
                onClick = actionStartActivity(MainActivity.statsIntent(context)),
            )
        }
    }
}
