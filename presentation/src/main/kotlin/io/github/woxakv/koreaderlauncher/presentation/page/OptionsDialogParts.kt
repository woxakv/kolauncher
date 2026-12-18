package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.presentation.settings.StepperRow

/* Building blocks shared by the widget options dialogs. */

/** The gap between two sections of an options dialog. */
@Composable
internal fun SectionGap() = Spacer(Modifier.height(KoSpacing.M))

/**
 * A section of radio rows, one per [options] entry. One that isn't [enabled] is greyed, with
 * [reason] under it.
 */
@Composable
internal fun <T> OptionsRadioGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    enabled: (T) -> Boolean = { true },
    reason: (T) -> String? = { null },
) {
    KoSection(title) {
        options.forEachIndexed { index, option ->
            if (index > 0) KoDivider()
            KoRadioRow(
                title = label(option),
                selected = option == selected,
                onSelect = { onSelect(option) },
                enabled = enabled(option),
                supporting = reason(option)?.takeUnless { enabled(option) },
            )
        }
    }
}

/** Whether the item being edited is drawn as a card, and how to change it; set by PageItemOptions. */
internal class ItemCardControl(val card: Boolean, val onCarry: (() -> Unit)?, val onChange: (Boolean) -> Unit)

internal val LocalItemCard = compositionLocalOf { ItemCardControl(false, null) {} }

/** The spacing the item being edited has of its own, the global one it otherwise follows, and how to change it. */
internal class ItemSpacingControl(val global: PageSpacing, val own: WidgetSpacing, val onChange: (WidgetSpacing) -> Unit)

internal val LocalItemSpacing = compositionLocalOf { ItemSpacingControl(PageSpacing(), WidgetSpacing()) {} }

/**
 * One own-or-global spacing: a switch to follow the global [globalDp], and when it is off a stepper
 * from 0 to 48 dp that starts at the global value.
 */
@Composable
private fun SpacingRows(title: String, ownDp: Int?, globalDp: Int, onChange: (Int?) -> Unit) {
    KoSwitchRow(
        title = stringResource(R.string.follow_global_spacing, title),
        checked = ownDp == null,
        onCheckedChange = { follow -> onChange(if (follow) null else globalDp) },
        supporting = stringResource(R.string.global_spacing_value, globalDp),
    )
    if (ownDp != null) {
        StepperRow(
            title = title,
            value = "$ownDp dp",
            description = null,
            canDecrease = ownDp > PageSpacing.MIN_DP,
            canIncrease = ownDp < PageSpacing.MAX_DP,
            onStep = { steps -> onChange(PageSpacing.coerce(ownDp + steps * PageSpacing.STEP_DP)) },
        )
    }
}

/** External and Gap spacing for the item being edited: each follows the global value or is its own. */
@Composable
internal fun ItemSpacingSection() {
    val control = LocalItemSpacing.current
    SectionGap()
    KoSection(stringResource(R.string.spacing)) {
        SpacingRows(
            title = stringResource(R.string.external_spacing),
            ownDp = control.own.externalDp,
            globalDp = control.global.externalHorizontalDp,
            onChange = { control.onChange(control.own.copy(externalDp = it)) },
        )
        KoDivider()
        SpacingRows(
            title = stringResource(R.string.gap_spacing),
            ownDp = control.own.gapDp,
            globalDp = control.global.gapDp,
            onChange = { control.onChange(control.own.copy(gapDp = it)) },
        )
    }
}

/** The "Show as Card" switch and the way to move to another Page that every widget's options offer. */
@Composable
internal fun ItemCardSection() {
    val control = LocalItemCard.current
    SectionGap()
    KoSection(stringResource(R.string.appearance_section)) {
        KoSwitchRow(stringResource(R.string.show_as_card), control.card, control.onChange)
    }
    ItemSpacingSection()
    control.onCarry?.let { carry ->
        SectionGap()
        KoSection(stringResource(R.string.page)) {
            KoRow(title = stringResource(R.string.move_to_page), onClick = carry, trailing = { RowAction(stringResource(R.string.pick_up)) })
        }
    }
}

/** The card switch, then where an item sits in a stack of overlapping items (only when it overlaps another). */
@Composable
internal fun StackingSection(overlapsOthers: Boolean, onRestack: (StackingAction) -> Unit) {
    ItemCardSection()
    if (!overlapsOthers) return
    SectionGap()
    KoSection(stringResource(R.string.stacking)) {
        StackingAction.entries.forEachIndexed { index, action ->
            if (index > 0) KoDivider()
            KoRow(title = action.label, onClick = { onRestack(action) })
        }
    }
}

/** Which app a tap opens: the chosen one's label, or [defaultLabel], and a way to choose. */
@Composable
internal fun OpensAppSection(title: String, appLabel: String?, defaultLabel: String, onChooseApp: () -> Unit) {
    SectionGap()
    KoSection(title) {
        KoRow(
            title = appLabel ?: defaultLabel,
            onClick = onChooseApp,
            trailing = { RowAction(stringResource(R.string.choose_app)) },
        )
    }
}

/** The label of a row's action, drawn bold so the row reads as tappable. */
@Composable
internal fun RowAction(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}

internal val HorizontalAlignment.label: String
    @Composable get() = when (this) {
        HorizontalAlignment.START -> stringResource(R.string.start)
        HorizontalAlignment.CENTER -> stringResource(R.string.centre)
        HorizontalAlignment.END -> stringResource(R.string.end)
    }

internal val StackingAction.label: String
    @Composable get() = when (this) {
        StackingAction.BRING_TO_FRONT -> stringResource(R.string.bring_to_front)
        StackingAction.BRING_FORWARD -> stringResource(R.string.bring_forward)
        StackingAction.SEND_BACKWARD -> stringResource(R.string.send_backward)
        StackingAction.SEND_TO_BACK -> stringResource(R.string.send_to_back)
    }
