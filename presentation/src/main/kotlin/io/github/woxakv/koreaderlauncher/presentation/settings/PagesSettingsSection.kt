package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.woxakv.koreaderlauncher.domain.page.PagePreset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing

/**
 * The Pages section of Settings: every Page in order, each with Rename, Up, Down and Remove, and a
 * button to add one. Removing a Page that holds widgets asks first; the only Page can't be removed.
 */
@Composable
fun PagesSettingsSection(
    pages: List<PageRow>,
    onAddPage: () -> Unit,
    onAddPreset: (PagePreset) -> Unit,
    notice: String? = null,
    onRenamePage: (pageId: String, name: String) -> Unit,
    onMovePage: (pageId: String, by: Int) -> Unit,
    onRemovePage: (pageId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Dialog targets are kept by Page id (a String) so they survive recreation.
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    var removingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
        KoSection("Pages") {
            pages.forEachIndexed { index, page ->
                key(page.id) {
                    if (index > 0) KoDivider()
                    PageSettingsRow(
                        page = page,
                        canMoveUp = index > 0,
                        canMoveDown = index < pages.lastIndex,
                        canRemove = pages.size > 1,
                        onRename = { renamingId = page.id },
                        onMove = { by -> onMovePage(page.id, by) },
                        onRemove = {
                            if (page.widgetCount == 0) onRemovePage(page.id) else removingId = page.id
                        },
                    )
                }
            }
        }
        notice?.let { Text(it, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium) }
        Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
            KoButton(onClick = onAddPage, label = "Add Page")
            PagePreset.entries.forEach { preset ->
                KoButton(onClick = { onAddPreset(preset) }, label = "Add ${preset.label} Page")
            }
        }
    }

    pages.firstOrNull { it.id == renamingId }?.let { page ->
        RenamePageDialog(
            currentName = page.name,
            onRename = { name ->
                renamingId = null
                onRenamePage(page.id, name)
            },
            onDismiss = { renamingId = null },
        )
    }

    pages.firstOrNull { it.id == removingId }?.let { page ->
        KoDialog(
            onDismissRequest = { removingId = null },
            title = { Text("Remove Page") },
            text = {
                val widgets = if (page.widgetCount == 1) "1 widget" else "${page.widgetCount} widgets"
                Text("Remove ${page.name}? Its $widgets will be removed too.")
            },
            confirmButton = {
                KoButton(
                    onClick = {
                        removingId = null
                        onRemovePage(page.id)
                    },
                    label = "Remove",
                    variant = KoButtonVariant.Primary,
                )
            },
            dismissButton = {
                KoButton(onClick = { removingId = null }, label = "Cancel", variant = KoButtonVariant.Text)
            },
        )
    }
}

@Composable
private fun PageSettingsRow(
    page: PageRow,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onRename: () -> Unit,
    onMove: (by: Int) -> Unit,
    onRemove: () -> Unit,
) {
    Column {
        KoRow(title = if (page.isCurrent) "${page.name} (shown)" else page.name)
        Row(Modifier.padding(horizontal = KoSpacing.S)) {
            KoButton(onClick = onRename, label = "Rename", variant = KoButtonVariant.Text)
            KoButton(onClick = { onMove(-1) }, label = "Up", variant = KoButtonVariant.Text, enabled = canMoveUp)
            KoButton(onClick = { onMove(+1) }, label = "Down", variant = KoButtonVariant.Text, enabled = canMoveDown)
            KoButton(onClick = onRemove, label = "Remove", variant = KoButtonVariant.Text, enabled = canRemove)
        }
    }
}

@Composable
private fun RenamePageDialog(
    currentName: String,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(currentName) }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Page") },
        text = { KoTextField(value = name, onValueChange = { name = it }) },
        confirmButton = {
            KoButton(
                onClick = { onRename(name) },
                label = "Rename",
                variant = KoButtonVariant.Primary,
                enabled = name.isNotBlank(),
            )
        },
        dismissButton = { KoButton(onClick = onDismiss, label = "Cancel", variant = KoButtonVariant.Text) },
    )
}
