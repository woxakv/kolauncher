package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.presentation.widget.StatsWidgetContent
import java.time.LocalDate

/**
 * The concrete GlanceAppWidget lives in :app (not :presentation) because it
 * needs MainActivity's Stats Intent, and MainActivity lives here.
 */
class StatsGlanceWidget(
    private val getReadingStatsSummary: GetReadingStatsSummaryUseCase,
    private val getDailyReadingStats: GetDailyReadingStatsUseCase,
) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // A failed fetch counts as no data, but this stays defensive so a bug
        // here surfaces as the widget's normal "no data" fallback rather than
        // leaving it frozen on stale data.
        val summary = runCatching {
            val stats = getDailyReadingStats(days = GetReadingStatsSummaryUseCase.LOOKBACK_DAYS).getOrNull().orEmpty()
            getReadingStatsSummary.summarize(stats, LocalDate.now())
        }.getOrNull()

        provideReadingContent(context, ReadingWidgetKind.READING_STATS) { _, _ ->
            StatsWidgetContent(
                summary = summary,
                onClick = actionStartActivity(MainActivity.statsIntent(context)),
            )
        }
    }
}
