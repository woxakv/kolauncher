package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoStepper
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.presentation.apps.ArrangementOptions
import io.github.woxakv.koreaderlauncher.domain.page.AppListEntry
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.ListDirection
import io.github.woxakv.koreaderlauncher.domain.page.MAX_APP_LIST_SLOT_COUNT
import io.github.woxakv.koreaderlauncher.domain.page.MIN_APP_LIST_SLOT_COUNT
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.domain.page.entries
import io.github.woxakv.koreaderlauncher.domain.page.label
import io.github.woxakv.koreaderlauncher.domain.page.resizeAppSlots
import io.github.woxakv.koreaderlauncher.domain.page.withApp
import io.github.woxakv.koreaderlauncher.domain.page.withCustomLabel

/**
 * An App List on the Page. A tap on an installed entry opens its app; a tap on an empty or
 * unavailable entry opens the picker for that slot. Entries don't take taps while editing.
 */
@Composable
internal fun AppListItem(itemId: String, appList: LauncherWidget.AppList, editing: Boolean, actions: PageItemActions) {
    var pickingSlot by remember { mutableStateOf<Int?>(null) }
    AppListWidget(
        entries = appList.entries(actions.installed),
        direction = appList.direction,
        alignment = appList.alignment,
        arrangement = appList.arrangement,
        font = appList.font,
        textSize = appList.textSize,
        onEntryTap = if (editing) null else { index, entry ->
            if (entry is AppListEntry.App) actions.launchEntry(entry) else pickingSlot = index
        },
    )
    pickingSlot?.let { slot ->
        AppListSlotPicker(onPick = { app -> actions.updateAppList(itemId) { it.withApp(slot, app) } }, onClose = { pickingSlot = null }, actions)
    }
}

/**
 * An App List's options, and the picker or rename dialog for one of its entries over them. Each
 * change applies at once.
 */
@Composable
internal fun AppListOptions(
    itemId: String,
    appList: LauncherWidget.AppList,
    overlapsOthers: Boolean,
    actions: PageItemActions,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
) {
    var pickingSlot by remember { mutableStateOf<Int?>(null) }
    var renamingSlot by remember { mutableStateOf<Int?>(null) }
    val update: ((LauncherWidget.AppList) -> LauncherWidget.AppList) -> Unit = { actions.updateAppList(itemId, it) }
    val entries = appList.entries(actions.installed)

    AppListOptionsDialog(
        appList = appList,
        entries = entries,
        overlapsOthers = overlapsOthers,
        onSlotCountChange = { count -> update { it.resizeAppSlots(count) } },
        onDirectionChange = { direction -> update { it.copy(direction = direction) } },
        onAlignmentChange = { alignment -> update { it.copy(alignment = alignment) } },
        onArrangementChange = { arrangement -> update { it.copy(arrangement = arrangement) } },
        onAppearanceChange = { change -> update(change) },
        onChooseApp = { pickingSlot = it },
        onRename = { renamingSlot = it },
        onClear = { slot -> update { it.withApp(slot, null) } },
        onRestack = onRestack,
        onDismiss = onDismiss,
    )

    pickingSlot?.let { slot ->
        AppListSlotPicker(onPick = { app -> update { it.withApp(slot, app) } }, onClose = { pickingSlot = null }, actions)
    }

    renamingSlot?.let { slot ->
        RenameAppListEntryDialog(
            currentLabel = entries.getOrNull(slot)?.label.orEmpty(),
            onSave = { label ->
                renamingSlot = null
                update { it.withCustomLabel(slot, label) }
            },
            onDismiss = { renamingSlot = null },
        )
    }
}

private fun PageItemActions.updateAppList(itemId: String, transform: (LauncherWidget.AppList) -> LauncherWidget.AppList) =
    update<LauncherWidget.AppList>(itemId) { transform(it) }

@Composable
private fun AppListSlotPicker(onPick: (AppId?) -> Unit, onClose: () -> Unit, actions: PageItemActions) {
    AppPickerDialog(
        title = stringResource(R.string.choose_app),
        noAppLabel = stringResource(R.string.leave_empty),
        onPick = { app ->
            onClose()
            onPick(app)
        },
        onDismiss = onClose,
        viewModel = actions.appPicker,
    )
}

/**
 * An App List's own settings (slot count, direction, alignment), its entries (choose an app, rename,
 * empty), plus where it sits in a stack of overlapping items.
 */
@Composable
internal fun AppListOptionsDialog(
    appList: LauncherWidget.AppList,
    entries: List<AppListEntry>,
    overlapsOthers: Boolean,
    onSlotCountChange: (Int) -> Unit,
    onDirectionChange: (ListDirection) -> Unit,
    onAlignmentChange: (HorizontalAlignment) -> Unit,
    onArrangementChange: (Arrangement) -> Unit,
    onChooseApp: (slot: Int) -> Unit,
    onRename: (slot: Int) -> Unit,
    onClear: (slot: Int) -> Unit,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
    onAppearanceChange: ((LauncherWidget.AppList) -> LauncherWidget.AppList) -> Unit = {},
) {
    val count = appList.slots.size
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_list_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KoSection(stringResource(R.string.apps)) {
                    KoRow(
                        title = stringResource(R.string.number_of_apps),
                        trailing = {
                            KoStepper(
                                value = "$count",
                                canDecrease = count > MIN_APP_LIST_SLOT_COUNT,
                                canIncrease = count < MAX_APP_LIST_SLOT_COUNT,
                                onStep = { onSlotCountChange(count + it) },
                            )
                        },
                    )
                }

                SectionGap()
                ArrangementOptions(appList.arrangement, onArrangementChange)

                // A Grid fills row by row, so it has no Direction.
                if (!appList.arrangement.isGrid) {
                    SectionGap()
                    OptionsRadioGroup(stringResource(R.string.direction), ListDirection.entries, appList.direction, { it.label }, onDirectionChange)
                }

                SectionGap()
                OptionsRadioGroup(
                    stringResource(R.string.alignment),
                    HorizontalAlignment.entries,
                    appList.alignment,
                    { it.label(appList.direction) },
                    onAlignmentChange,
                )

                SectionGap()
                KoSection(stringResource(R.string.entries)) {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) KoDivider()
                        SlotRow(index, entry, onChooseApp, onRename, onClear)
                    }
                }

                SectionGap()
                AppListAdvancedAppearance(appList, onAppearanceChange)

                StackingSection(overlapsOthers, onRestack)
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.ok), variant = KoButtonVariant.Primary) },
    )
}

@Composable
private fun SlotRow(
    index: Int,
    entry: AppListEntry,
    onChooseApp: (Int) -> Unit,
    onRename: (Int) -> Unit,
    onClear: (Int) -> Unit,
) {
    val unavailable = if (entry is AppListEntry.Unavailable) " " + stringResource(R.string.unavailable_mark) else ""
    Column {
        KoRow(
            title = "${index + 1}. ${entry.label ?: stringResource(R.string.empty_entry)}$unavailable",
            onClick = { onChooseApp(index) },
            trailing = { RowAction(stringResource(if (entry == AppListEntry.Empty) R.string.choose_app else R.string.change)) },
        )
        if (entry != AppListEntry.Empty) {
            Row(Modifier.padding(horizontal = KoSpacing.S)) {
                KoButton(onClick = { onRename(index) }, label = stringResource(R.string.rename), variant = KoButtonVariant.Text)
                KoButton(onClick = { onClear(index) }, label = stringResource(R.string.empty_action), variant = KoButtonVariant.Text)
            }
        }
    }
}

/** Renames one entry. Saving a blank name goes back to the app's own label. */
@Composable
internal fun RenameAppListEntryDialog(
    currentLabel: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(currentLabel) }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_entry)) },
        text = {
            Column {
                KoTextField(
                    value = text,
                    onValueChange = { text = it },
                    supportingText = stringResource(R.string.blank_keeps_app_name),
                )
            }
        },
        confirmButton = { KoButton(onClick = { onSave(text) }, label = stringResource(R.string.rename), variant = KoButtonVariant.Primary) },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}

private val ListDirection.label: String
    @Composable get() = when (this) {
        ListDirection.VERTICAL -> stringResource(R.string.vertical)
        ListDirection.HORIZONTAL -> stringResource(R.string.horizontal)
    }

/** Across a horizontal list, start/centre/end read as top/centre/bottom. */
@Composable
private fun HorizontalAlignment.label(direction: ListDirection): String = when (this) {
    HorizontalAlignment.START -> if (direction == ListDirection.HORIZONTAL) stringResource(R.string.top) else stringResource(R.string.start)
    HorizontalAlignment.CENTER -> stringResource(R.string.centre)
    HorizontalAlignment.END -> if (direction == ListDirection.HORIZONTAL) stringResource(R.string.bottom) else stringResource(R.string.end)
}
