package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.content.Context
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.woxakv.koreaderlauncher.domain.model.ActivityHeatmapSettings
import androidx.glance.LocalSize
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.presentation.widget.CalendarGridGraphWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.assignBuckets
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetTextScale
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetText
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.presentation.widget.LocalWidgetSpacing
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
        val settings = runCatching {
            getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, id).toActivityHeatmapSettings()
        }.getOrDefault(ActivityHeatmapSettings())
        val days = settings.range.days
        val buckets = runCatching {
            getDailyReadingStats(days = days).getOrNull().orEmpty()
        }
            .getOrNull()
            ?.let { stats -> assignBuckets(stats, days, today, settings.metric::valueOf) }

        provideReadingContent(context, ReadingWidgetKind.ACTIVITY_HEATMAP) { dark, accent ->
            // Drawn for the box the widget has (inside its padding), so a larger widget gets larger cells.
            val size = LocalSize.current
            val text = LocalWidgetText.current
            val textScale = LocalWidgetTextScale.current * text.factor(TextRole.CAPTION)
            val screen = context.resources.displayMetrics
            val typeface = text.typeface(TextRole.CAPTION)
            val spacing = LocalWidgetSpacing.current
            val heatmap = remember(dark, accent, size, textScale, settings, typeface, spacing) {
                buckets?.let {
                    renderHeatmapFor(it, today, days, size, textScale, screen.density, screen.widthPixels, screen.heightPixels, dark, accent, typeface, spacing.externalHorizontalDp, spacing.externalVerticalDp)
                }
            }
            CalendarGridGraphWidgetContent(
                bitmap = heatmap,
                onClick = actionStartActivity(MainActivity.statsIntent(context)),
            )
        }
    }
}
