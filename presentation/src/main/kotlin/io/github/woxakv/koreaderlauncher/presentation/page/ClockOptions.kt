package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction

/**
 * A Clock's options and, once "Choose App" is pressed, the picker for the app it opens (the options
 * close while it shows). Each change applies at once.
 */
@Composable
internal fun ClockOptions(
    itemId: String,
    clock: LauncherWidget.Clock,
    overlapsOthers: Boolean,
    actions: PageItemActions,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
) {
    var choosingApp by remember { mutableStateOf(false) }
    if (choosingApp) {
        AppPickerDialog(
            title = "Choose Clock App",
            noAppLabel = "Use System Alarms",
            onPick = { app ->
                actions.update<LauncherWidget.Clock>(itemId) { it.copy(app = app) }
                onDismiss()
            },
            onDismiss = onDismiss,
            viewModel = actions.appPicker,
        )
    } else {
        ClockOptionsDialog(
            clock = clock,
            appLabel = clock.app?.let(actions::labelOf),
            overlapsOthers = overlapsOthers,
            onAlignmentChange = { alignment ->
                actions.update<LauncherWidget.Clock>(itemId) { it.copy(alignment = alignment) }
            },
            onShowDateChange = { show -> actions.update<LauncherWidget.Clock>(itemId) { it.copy(showDate = show) } },
            onChooseApp = { choosingApp = true },
            onRestack = onRestack,
            onDismiss = onDismiss,
        )
    }
}

/** A Clock's own settings, plus where it sits in a stack of overlapping items. */
@Composable
internal fun ClockOptionsDialog(
    clock: LauncherWidget.Clock,
    appLabel: String?,
    overlapsOthers: Boolean,
    onAlignmentChange: (HorizontalAlignment) -> Unit,
    onShowDateChange: (Boolean) -> Unit,
    onChooseApp: () -> Unit,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clock Options") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionsRadioGroup("Alignment", HorizontalAlignment.entries, clock.alignment, { it.label }, onAlignmentChange)
                SectionGap()
                KoSection("Display") {
                    KoSwitchRow("Show Date", clock.showDate, onShowDateChange)
                }
                OpensAppSection("Opens", appLabel, CLOCK_DEFAULT_APP_LABEL, onChooseApp)
                StackingSection(overlapsOthers, onRestack)
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = "OK", variant = KoButtonVariant.Primary) },
    )
}

private const val CLOCK_DEFAULT_APP_LABEL = "The system alarm screen"
