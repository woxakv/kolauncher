package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.glance.LocalContext
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.woxakv.koreaderlauncher.domain.model.ReadingStatsSummary

// Used when there is no reading history yet, so every requested StatItem
// still renders with a "0" value rather than the row being omitted.
private val zeroSummary = ReadingStatsSummary(
    avgMinutesLast7Days = 0,
    streakDays = 0,
    minutesToday = 0,
    pagesToday = 0,
    minutesThisMonth = 0,
    pagesThisMonth = 0,
    minutesThisWeek = 0,
    pagesThisWeek = 0,
)

/**
 * Pure Glance content: no reference to MainActivity/KOReader package
 * lookups or any other Android component construction, so the tap action is
 * passed in rather than built here (only the app module has that context).
 */
@Composable
fun StatsWidgetContent(
    summary: ReadingStatsSummary?,
    rows: List<List<StatItem>> = DEFAULT_STAT_ROWS,
    onClick: Action,
    // Semi-transparent by default (see WidgetPalette's
    // background) so the standalone widget stays readable against
    // a busy wallpaper - only takes effect here, since the Combined widget
    // always passes an explicit modifier and apply the same background once to
    // its own outer container instead.
    modifier: GlanceModifier = GlanceModifier.fillMaxSize().background(LocalWidgetPalette.current.background),
) {
    val resolvedSummary = summary ?: zeroSummary
    val resources = LocalContext.current.resources
    val spacing = LocalWidgetSpacing.current
    val gap = spacing.gapDp.dp

    Column(
        modifier = modifier
            .padding(horizontal = spacing.externalHorizontalDp.dp, vertical = spacing.externalVerticalDp.dp)
            .clickable(onClick),
        // Centers the two rows within whatever height the widget is given
        // rather than top-aligning them - otherwise a box taller than the
        // content strictly needs (e.g. the standalone widget's minHeight,
        // sized generously for the longest possible values) leaves visible
        // dead space below instead of looking intentional. Same fix as
        // CurrentlyReadingWidgetContent.kt's root Row from plan 009.
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rows.forEachIndexed { rowIndex, row ->
            if (row.size <= 2) {
                // This Month/This Week: one line per stat, each centered.
                // Previously shared a single line ("This Month: 4h 36m ·
                // 352 pages   This Week: 32m · 57 pages") to keep this
                // row the same height as row 1's label - but real
                // long-term usage produces values wide enough that the
                // combined line no longer fits, and Glance/RemoteViews
                // doesn't reflow a Row predictably when that happens: it
                // silently clipped against the parent's fixed height
                // instead of wrapping visibly. Always-two-lines trades a
                // little vertical space for a height that's now fixed and
                // computable regardless of how large the values get. Only
                // the value half is bold (matches row 1's label/value
                // weight split) - Glance's Text has no per-span styling,
                // so each line still needs separate label/value Text
                // elements side by side rather than one formatted string.
                row.forEachIndexed { itemIndex, item ->
                    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        WidgetText(
                            text = "${item.label(resources)}: ",
                            style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(14)),
                            role = TextRole.CAPTION,
                        )
                        WidgetText(
                            text = item.value(resolvedSummary, resources),
                            style = TextStyle(color = LocalWidgetPalette.current.text, fontWeight = FontWeight.Bold, fontSize = widgetSp(14)),
                            role = TextRole.SECTION_HEADER,
                        )
                    }
                    if (itemIndex != row.lastIndex) {
                        Spacer(GlanceModifier.height(gap))
                    }
                }
            } else {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    row.forEachIndexed { index, item ->
                        // Space between: the first stat starts at the left edge of the box, the last ends at the
                        // right edge, and the gaps between them are equal.
                        if (index > 0) Spacer(GlanceModifier.defaultWeight())
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            WidgetText(
                                text = item.label(resources),
                                style = TextStyle(color = LocalWidgetPalette.current.text, fontSize = widgetSp(12), textAlign = TextAlign.Center),
                                role = TextRole.CAPTION,
                            )
                            Spacer(GlanceModifier.height(gap))
                            WidgetText(
                                text = item.value(resolvedSummary, resources),
                                style = TextStyle(
                                    color = LocalWidgetPalette.current.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = widgetSp(20),
                                    textAlign = TextAlign.Center,
                                ),
                                role = TextRole.SECTION_HEADER,
                            )
                        }
                    }
                }
            }
            if (rowIndex != rows.lastIndex) {
                Spacer(GlanceModifier.height(gap))
            }
        }
    }
}
