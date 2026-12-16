package io.github.woxakv.koreaderlauncher.presentation.stats

import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.widget.formatDurationLabel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.volumeKeyScroll
import android.graphics.Bitmap
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFilterChipRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary
import io.github.woxakv.koreaderlauncher.domain.model.StatsBucket
import io.github.woxakv.koreaderlauncher.domain.model.StatsGranularity
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.ReadingActivitySection
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.StatsRowSection
import io.github.woxakv.koreaderlauncher.presentation.widget.IN_APP_LIBRARY_STAT_ROW
import io.github.woxakv.koreaderlauncher.presentation.widget.IN_APP_STAT_ROWS
import io.github.woxakv.koreaderlauncher.presentation.widget.StatItem
import io.github.woxakv.koreaderlauncher.presentation.widget.labelRes


@Composable
fun StatsScreen(
    summary: ReadingStatsSummary?,
    buckets: List<StatsBucket>,
    granularity: StatsGranularity,
    heatmapBitmap: Bitmap?,
    heatmapMetric: HeatmapMetric,
    onGranularitySelected: (StatsGranularity) -> Unit,
    onHeatmapMetricSelected: (HeatmapMetric) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val scroll = rememberScrollState()
    Column(modifier = modifier.fillMaxSize().volumeKeyScroll(scroll).padding(KoSpacing.M).verticalScroll(scroll)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.stats_title),
                style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
                modifier = Modifier.weight(1f),
            )
            KoButton(onClick = onRefresh, label = stringResource(R.string.refresh), variant = KoButtonVariant.Text)
        }
        Spacer(Modifier.height(KoSpacing.M))

        StatsRowSection(
            summary = summary,
            rows = IN_APP_STAT_ROWS.take(1),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.L))

        PeriodStatsTable(summary = summary, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(KoSpacing.L))

        StatsRowSection(
            summary = summary,
            rows = listOf(IN_APP_LIBRARY_STAT_ROW),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.L))

        KoFilterChipRow(
            options = listOf(
                HeatmapMetric.PAGES to stringResource(R.string.period_pages),
                HeatmapMetric.TIME to stringResource(R.string.period_time),
            ),
            selected = heatmapMetric,
            onSelected = onHeatmapMetricSelected,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.L))

        ReadingActivitySection(bitmap = heatmapBitmap, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(KoSpacing.L))

        KoFilterChipRow(
            options = listOf(
                StatsGranularity.DAY to stringResource(R.string.period_day),
                StatsGranularity.MONTH to stringResource(R.string.period_month),
                StatsGranularity.YEAR to stringResource(R.string.period_year),
            ),
            selected = granularity,
            onSelected = onGranularitySelected,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.L))

        Text(stringResource(R.string.reading_time), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        BarChart(
            buckets = buckets,
            valueSelector = { it.minutesRead },
            modifier = Modifier.fillMaxWidth(),
            valueFormatter = { formatDurationLabel(it, resources) },
        )
        Spacer(Modifier.height(KoSpacing.L))

        Text(stringResource(R.string.pages_read), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        BarChart(buckets = buckets, valueSelector = { it.pagesRead }, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Bordered 3-column table (Period | Time | Pages) of the four always-shown
 * period totals (week/month/year/all time) - independent of the granularity
 * chips below it, per plan.md's "period cards vs. graph granularity"
 * decision. A header row labels the Time/Pages columns; below it, the
 * period label is left-aligned in column 1 while the time and pages values
 * are each right-aligned in their own column, split out of the combined
 * "Xh Ym · N pages" string so they line up as true columns instead of one
 * run-on value. All 3 columns are `weight(1f)`-bounded so no cell can
 * collide with another regardless of value length - the same technique
 * that fixed a genuine overlap bug in the original 2-column `titleLarge`
 * attempt (caught during step 8 device verification, which is also why
 * this table uses `bodyMedium` rather than a larger style).
 */
@Composable
private fun PeriodStatsTable(summary: ReadingStatsSummary?, modifier: Modifier = Modifier) {
    val colors = LocalKoColors.current
    val resources = LocalContext.current.resources
    Column(modifier = modifier.koBorder(colors.gray500, RoundedCornerShape(LocalKoShape.current.cornerRadius))) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S)) {
            Text(text = "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.period_time),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.gray700,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.period_pages),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.gray700,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        val rows = listOf(
            StatItem.THIS_WEEK to (summary?.minutesThisWeek to summary?.pagesThisWeek),
            StatItem.THIS_MONTH to (summary?.minutesThisMonth to summary?.pagesThisMonth),
            StatItem.THIS_YEAR to (summary?.minutesThisYear to summary?.pagesThisYear),
            StatItem.ALL_TIME to (summary?.minutesAllTime to summary?.pagesAllTime),
        )
        rows.forEach { (item, values) ->
            val (minutes, pages) = values
            KoDivider()
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S)) {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = minutes?.let { formatDurationLabel(it, resources) } ?: "—",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pages?.toString() ?: "—",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
