package io.github.woxakv.koreaderlauncher.presentation.page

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
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction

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
    label: (T) -> String,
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

/** The "Show as Card" switch and the way to move to another Page that every widget's options offer. */
@Composable
internal fun ItemCardSection() {
    val control = LocalItemCard.current
    SectionGap()
    KoSection("Appearance") {
        KoSwitchRow("Show as Card", control.card, control.onChange)
    }
    control.onCarry?.let { carry ->
        SectionGap()
        KoSection("Page") {
            KoRow(title = "Move to Another Page", onClick = carry, trailing = { RowAction("Pick Up") })
        }
    }
}

/** The card switch, then where an item sits in a stack of overlapping items (only when it overlaps another). */
@Composable
internal fun StackingSection(overlapsOthers: Boolean, onRestack: (StackingAction) -> Unit) {
    ItemCardSection()
    if (!overlapsOthers) return
    SectionGap()
    KoSection("Stacking") {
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
            trailing = { RowAction("Choose App") },
        )
    }
}

/** The label of a row's action, drawn bold so the row reads as tappable. */
@Composable
internal fun RowAction(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}

internal val HorizontalAlignment.label: String
    get() = when (this) {
        HorizontalAlignment.START -> "Start"
        HorizontalAlignment.CENTER -> "Centre"
        HorizontalAlignment.END -> "End"
    }

internal val StackingAction.label: String
    get() = when (this) {
        StackingAction.BRING_TO_FRONT -> "Bring to Front"
        StackingAction.BRING_FORWARD -> "Bring Forward"
        StackingAction.SEND_BACKWARD -> "Send Backward"
        StackingAction.SEND_TO_BACK -> "Send to Back"
    }
