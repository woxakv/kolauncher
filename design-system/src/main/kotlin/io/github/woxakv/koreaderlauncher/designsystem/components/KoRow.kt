package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.koCardFill
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoAccent
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/**
 * A row of a card: [title], optional [supporting] text and a [trailing] slot, at least 56dp high.
 * The whole row is the tap area when [onClick] is set.
 */
@Composable
fun KoRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    /** Something before the text, such as a book's cover. */
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    KoRowLayout(
        title = title,
        supporting = supporting,
        modifier = if (onClick != null) modifier.clickable(role = Role.Button, onClick = onClick) else modifier,
        trailing = trailing,
        leading = leading,
    )
}

@Composable
private fun KoRowLayout(
    title: String,
    supporting: String?,
    modifier: Modifier,
    trailing: (@Composable RowScope.() -> Unit)?,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = LocalKoColors.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = KoRowMetrics.MinRowHeight)
            .padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Box(Modifier.padding(start = KoSpacing.M))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.styleFor(KoTextRole.Body), color = colors.ink)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.styleFor(KoTextRole.Supporting), color = colors.gray700)
            }
        }
        if (trailing != null) {
            Box(Modifier.padding(start = KoSpacing.M))
            trailing()
        }
    }
}

/** A row with a switch: the whole row toggles. */
@Composable
fun KoSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true,
) {
    KoRowLayout(
        title = title,
        supporting = supporting,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        trailing = { KoSwitchMark(checked, enabled) },
    )
}

/** A row with a radio mark: the whole row selects. */
@Composable
fun KoRadioRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true,
) {
    KoRowLayout(
        title = title,
        supporting = supporting,
        modifier = modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onSelect,
        ),
        trailing = { KoRadioMark(selected, enabled) },
    )
}

/** A row with a check mark: the whole row toggles. */
@Composable
fun KoCheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true,
) {
    KoRowLayout(
        title = title,
        supporting = supporting,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        trailing = { KoCheckMark(checked, enabled) },
    )
}

// The marks only draw; the row owns the tap and the semantics. Each sits in a 48dp box.

@Composable
private fun KoSwitchMark(on: Boolean, enabled: Boolean) {
    val colors = LocalKoColors.current
    val accent = LocalKoAccent.current
    val line = if (enabled) colors.gray500 else colors.gray300
    val fill = if (!enabled) colors.gray300 else accent?.color ?: colors.ink
    Box(Modifier.sizeIn(minWidth = KoRowMetrics.MinTarget, minHeight = KoRowMetrics.MinTarget), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = 52.dp, height = 32.dp)
                .background(if (on) fill else koCardFill(), CircleShape)
                .border(BorderStroke(KoShape.OutlineWidth, if (on) fill else line), CircleShape)
                .padding(4.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(24.dp).background(if (on) accent?.onColor?.takeIf { enabled } ?: colors.paper else line, CircleShape))
        }
    }
}

@Composable
private fun KoRadioMark(selected: Boolean, enabled: Boolean) {
    val colors = LocalKoColors.current
    val line = if (!enabled) colors.gray300 else if (selected) LocalKoAccent.current?.color ?: colors.ink else colors.ink
    Box(Modifier.sizeIn(minWidth = KoRowMetrics.MinTarget, minHeight = KoRowMetrics.MinTarget), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(24.dp).border(BorderStroke(2.dp, line), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(12.dp).background(line, CircleShape))
        }
    }
}

@Composable
private fun KoCheckMark(checked: Boolean, enabled: Boolean) {
    val colors = LocalKoColors.current
    val accent = LocalKoAccent.current
    val line = if (!enabled) colors.gray300 else if (checked) accent?.color ?: colors.ink else colors.ink
    val shape = RoundedCornerShape(KoShape.SmallRadius)
    Box(Modifier.sizeIn(minWidth = KoRowMetrics.MinTarget, minHeight = KoRowMetrics.MinTarget), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(24.dp)
                .background(if (checked) line else koCardFill(), shape)
                .border(BorderStroke(2.dp, line), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Text("✓", style = MaterialTheme.typography.styleFor(KoTextRole.Caption), color = accent?.onColor?.takeIf { enabled } ?: colors.paper)
        }
    }
}
