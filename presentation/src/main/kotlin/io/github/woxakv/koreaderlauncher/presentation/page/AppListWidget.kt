package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalCustomFonts
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Spacer
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.presentation.apps.dp
import io.github.woxakv.koreaderlauncher.domain.page.AppListEntry
import io.github.woxakv.koreaderlauncher.presentation.apps.AppIcon
import io.github.woxakv.koreaderlauncher.domain.page.label
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.ListDirection

/**
 * The App List Launcher widget: one line of text per entry (with its icon if [icons] says so), sharing the item's length equally along
 * [direction]. [alignment] places each entry across the list (start/centre/end of its row when
 * vertical, top/centre/bottom of its column when horizontal). An empty slot shows a placeholder (with a
 * "+" for its icon) and an uninstalled app is dimmed.
 *
 * [onEntryTap] is null while the Page is being edited, so taps reach the grid and select instead.
 */
@Composable
fun AppListWidget(
    entries: List<AppListEntry>,
    direction: ListDirection,
    alignment: HorizontalAlignment,
    onEntryTap: ((index: Int, entry: AppListEntry) -> Unit)?,
    modifier: Modifier = Modifier,
    arrangement: Arrangement = Arrangement(),
    font: FontRef? = null,
    textSize: Int? = null,
) {
    var textStyle = MaterialTheme.typography.titleLarge
    LocalCustomFonts.current.override(TextRole.SECTION_HEADER, font)?.let { textStyle = textStyle.copy(fontFamily = it) }
    textSize?.let { textStyle = textStyle.copy(fontSize = it.sp, lineHeight = (it + 6).sp) }
    val horizontal = direction == ListDirection.HORIZONTAL
    val slotAlignment = when (alignment) {
        HorizontalAlignment.START -> if (horizontal) Alignment.TopStart else Alignment.CenterStart
        HorizontalAlignment.CENTER -> Alignment.Center
        HorizontalAlignment.END -> if (horizontal) Alignment.BottomStart else Alignment.CenterEnd
    }
    val slot: @Composable (Modifier, Int, AppListEntry) -> Unit = { slotModifier, index, entry ->
        AppListSlot(entry, slotAlignment, arrangement, textStyle, onEntryTap?.let { tap -> { tap(index, entry) } }, slotModifier)
    }

    val spacing = LocalContentSpacing.current
    val gap = spacing.gapDp.dp
    val padded = modifier.padding(spacing.externalPadding())
    if (arrangement.isGrid) {
        // A Grid fills row by row and has no Direction; the rows share the height.
        Column(padded.fillMaxSize(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
            entries.withIndex().chunked(arrangement.columns).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
                    row.forEach { (index, entry) -> slot(Modifier.weight(1f).fillMaxHeight(), index, entry) }
                    repeat(arrangement.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    } else if (horizontal) {
        Row(padded.fillMaxSize(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
            entries.forEachIndexed { index, entry -> slot(Modifier.weight(1f).fillMaxHeight(), index, entry) }
        }
    } else {
        Column(padded.fillMaxSize(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
            entries.forEachIndexed { index, entry -> slot(Modifier.weight(1f).fillMaxWidth(), index, entry) }
        }
    }
}

@Composable
private fun AppListSlot(
    entry: AppListEntry,
    contentAlignment: Alignment,
    arrangement: Arrangement,
    textStyle: TextStyle,
    onTap: (() -> Unit)?,
    modifier: Modifier,
) {
    val label = entry.label ?: stringResource(R.string.empty_slot)
    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .then(if (onTap != null) Modifier.slotTap(label, onTap) else Modifier)
            .padding(horizontal = KoSpacing.XS),
    ) {
        // An installed app shows its icon, an empty slot a "+"; an uninstalled app has neither.
        val app = (entry as? AppListEntry.App)?.app
        val empty = entry == AppListEntry.Empty
        val iconSize = arrangement.iconSize.dp
        val icon: @Composable (Modifier) -> Unit = { iconModifier ->
            if (app != null) AppIcon(app, iconModifier, iconSize) else if (empty) AddAppIcon(iconModifier, iconSize)
        }
        // An uninstalled app has no icon, so its name stays even where names are hidden.
        val hasIcon = app != null || empty
        val showLabel = arrangement.showsLabel || !hasIcon
        val labelContent: @Composable (Modifier) -> Unit = { labelModifier ->
            Text(
                text = label,
                style = textStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (arrangement.isGrid) TextAlign.Center else null,
                modifier = labelModifier.then(if (hasIcon) Modifier else Modifier.alpha(DIMMED_ALPHA)),
            )
        }
        if (arrangement.isGrid) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (arrangement.showsIcon && hasIcon) icon(Modifier)
                if (showLabel) labelContent(Modifier)
            }
            return@Box
        }
        val icons = arrangement.icons
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icons == IconPosition.LEFT) icon(Modifier.padding(end = KoSpacing.S))
            if (icons == IconPosition.ONLY && hasIcon) icon(Modifier)
            if (showLabel) labelContent(Modifier.weight(1f, fill = false))
            if (icons == IconPosition.RIGHT) icon(Modifier.padding(start = KoSpacing.S))
        }
    }
}

/** Stands where an empty slot's app icon would be. Decorative: the slot itself takes the tap. */
@Composable
private fun AddAppIcon(modifier: Modifier, iconSize: Dp) {
    val color = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.size(iconSize).padding(3.dp)) {
        val stroke = 2.dp.toPx()
        drawRoundRect(color, cornerRadius = CornerRadius(6.dp.toPx()), style = Stroke(stroke))
        val arm = size.minDimension / 4
        drawLine(color, center.copy(x = center.x - arm), center.copy(x = center.x + arm), stroke)
        drawLine(color, center.copy(y = center.y - arm), center.copy(y = center.y + arm), stroke)
    }
}

/**
 * A tap on one entry. Unlike clickable, it never consumes the press, so a long-press still reaches
 * the grid (which starts editing) and a swipe still reaches the Page; a press held past the
 * long-press timeout is not a tap.
 */
@Composable
private fun Modifier.slotTap(label: String, onTap: () -> Unit): Modifier {
    val tap by rememberUpdatedState(onTap)
    return this
        .semantics {
            role = Role.Button
            onClick(label = label) { tap(); true }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                if (up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                    up.consume()
                    tap()
                }
            }
        }
}

private const val DIMMED_ALPHA = 0.4f
