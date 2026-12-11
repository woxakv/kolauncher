package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing

/**
 * One chip, at least 48dp tall. Selected = bold label and a 2dp outline in the selection colour;
 * not selected = regular label and a 1dp gray outline.
 */
@Composable
private fun KoChip(label: String, selected: Boolean, role: Role, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val base = Modifier
        .heightIn(min = 48.dp)
        .clip(shape)
        // A selected chip keeps its 2dp outline whatever the Border width, so the choice still shows.
        .let { if (selected) it.border(BorderStroke(2.dp, scheme.primary), shape) else it.koBorder(scheme.outline, shape) }
    val tappable = if (role == Role.Checkbox) {
        base.toggleable(value = selected, role = role, onValueChange = { onClick() })
    } else {
        base.selectable(selected = selected, role = role, onClick = onClick)
    }
    Box(modifier = tappable.padding(horizontal = KoSpacing.M), contentAlignment = Alignment.Center) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = scheme.onSurface,
        )
    }
}

/** Single-choice chips that wrap onto further lines; the chosen one is bold and outlined 2dp. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> KoFilterChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
        verticalArrangement = Arrangement.spacedBy(KoSpacing.S),
    ) {
        options.forEach { (value, label) ->
            KoChip(label, value == selected, Role.RadioButton) { onSelected(value) }
        }
    }
}

/** Multi-select sibling of [KoFilterChipRow]: any number of chips on, toggled one at a time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> KoMultiSelectFilterChipRow(
    options: List<Pair<T, String>>,
    selected: Set<T>,
    onToggle: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
        verticalArrangement = Arrangement.spacedBy(KoSpacing.S),
    ) {
        options.forEach { (value, label) ->
            KoChip(label, value in selected, Role.Checkbox) { onToggle(value) }
        }
    }
}
