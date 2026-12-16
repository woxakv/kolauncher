package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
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
            title = stringResource(R.string.choose_clock_app),
            noAppLabel = stringResource(R.string.use_system_alarms),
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
            onAppearanceChange = { change -> actions.update<LauncherWidget.Clock>(itemId) { change(it) } },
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
    onAppearanceChange: ((LauncherWidget.Clock) -> LauncherWidget.Clock) -> Unit = {},
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clock_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionsRadioGroup(stringResource(R.string.alignment), HorizontalAlignment.entries, clock.alignment, { it.label }, onAlignmentChange)
                SectionGap()
                KoSection(stringResource(R.string.display)) {
                    KoSwitchRow(stringResource(R.string.show_date), clock.showDate, onShowDateChange)
                }
                OpensAppSection(stringResource(R.string.opens), appLabel, stringResource(R.string.system_alarm_screen), onChooseApp)
                SectionGap()
                ClockAdvancedAppearance(clock, onAppearanceChange)
                StackingSection(overlapsOthers, onRestack)
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.ok), variant = KoButtonVariant.Primary) },
    )
}

