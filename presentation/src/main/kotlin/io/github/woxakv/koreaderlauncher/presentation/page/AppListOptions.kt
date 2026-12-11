package io.github.woxakv.koreaderlauncher.presentation.page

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
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.presentation.apps.label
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
        icons = appList.icons,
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
        onIconsChange = { icons -> update { it.copy(icons = icons) } },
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
        title = "Choose App",
        noAppLabel = "Leave Empty",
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
    onIconsChange: (IconPosition) -> Unit,
    onChooseApp: (slot: Int) -> Unit,
    onRename: (slot: Int) -> Unit,
    onClear: (slot: Int) -> Unit,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val count = appList.slots.size
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text("App List Options") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KoSection("Apps") {
                    KoRow(
                        title = "Number of Apps",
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
                OptionsRadioGroup("Direction", ListDirection.entries, appList.direction, { it.label }, onDirectionChange)

                SectionGap()
                OptionsRadioGroup(
                    "Alignment",
                    HorizontalAlignment.entries,
                    appList.alignment,
                    { it.label(appList.direction) },
                    onAlignmentChange,
                )

                SectionGap()
                OptionsRadioGroup("App Icons", IconPosition.entries, appList.icons, { it.label }, onIconsChange)

                SectionGap()
                KoSection("Entries") {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) KoDivider()
                        SlotRow(index, entry, onChooseApp, onRename, onClear)
                    }
                }

                StackingSection(overlapsOthers, onRestack)
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = "OK", variant = KoButtonVariant.Primary) },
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
    val unavailable = if (entry is AppListEntry.Unavailable) " (unavailable)" else ""
    Column {
        KoRow(
            title = "${index + 1}. ${entry.label ?: "Empty"}$unavailable",
            onClick = { onChooseApp(index) },
            trailing = { RowAction(if (entry == AppListEntry.Empty) "Choose App" else "Change") },
        )
        if (entry != AppListEntry.Empty) {
            Row(Modifier.padding(horizontal = KoSpacing.S)) {
                KoButton(onClick = { onRename(index) }, label = "Rename", variant = KoButtonVariant.Text)
                KoButton(onClick = { onClear(index) }, label = "Empty", variant = KoButtonVariant.Text)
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
        title = { Text("Rename Entry") },
        text = {
            Column {
                KoTextField(
                    value = text,
                    onValueChange = { text = it },
                    supportingText = "Leave blank to use the app's own name.",
                )
            }
        },
        confirmButton = { KoButton(onClick = { onSave(text) }, label = "Rename", variant = KoButtonVariant.Primary) },
        dismissButton = { KoButton(onClick = onDismiss, label = "Cancel", variant = KoButtonVariant.Text) },
    )
}

private val ListDirection.label: String
    get() = when (this) {
        ListDirection.VERTICAL -> "Vertical"
        ListDirection.HORIZONTAL -> "Horizontal"
    }

/** Across a horizontal list, start/centre/end read as top/centre/bottom. */
private fun HorizontalAlignment.label(direction: ListDirection): String = when (this) {
    HorizontalAlignment.START -> if (direction == ListDirection.HORIZONTAL) "Top" else "Start"
    HorizontalAlignment.CENTER -> "Centre"
    HorizontalAlignment.END -> if (direction == ListDirection.HORIZONTAL) "Bottom" else "End"
}
