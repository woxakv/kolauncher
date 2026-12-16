package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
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
    skippedWidgets: Int = 0,
    onRenamePage: (pageId: String, name: String) -> Unit,
    onMovePage: (pageId: String, by: Int) -> Unit,
    onRemovePage: (pageId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Dialog targets are kept by Page id (a String) so they survive recreation.
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    var removingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
        KoSection(stringResource(R.string.pages)) {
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
        if (skippedWidgets > 0) {
            Text(
                pluralStringResource(R.plurals.preset_widgets_skipped, skippedWidgets, skippedWidgets),
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
            KoButton(onClick = onAddPage, label = stringResource(R.string.add_page))
            PagePreset.entries.forEach { preset ->
                KoButton(onClick = { onAddPreset(preset) }, label = stringResource(if (preset == PagePreset.MINIMAL) R.string.add_minimal_page else R.string.add_dashboard_page))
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
            title = { Text(stringResource(R.string.remove_page)) },
            text = {
                Text(pluralStringResource(R.plurals.remove_page_warning, page.widgetCount, page.name, page.widgetCount))
            },
            confirmButton = {
                KoButton(
                    onClick = {
                        removingId = null
                        onRemovePage(page.id)
                    },
                    label = stringResource(R.string.delete_page_button),
                    variant = KoButtonVariant.Primary,
                )
            },
            dismissButton = {
                KoButton(onClick = { removingId = null }, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text)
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
        KoRow(title = if (page.isCurrent) stringResource(R.string.page_shown, page.name) else page.name)
        Row(Modifier.padding(horizontal = KoSpacing.S)) {
            KoButton(onClick = onRename, label = stringResource(R.string.rename), variant = KoButtonVariant.Text)
            KoButton(onClick = { onMove(-1) }, label = stringResource(R.string.up), variant = KoButtonVariant.Text, enabled = canMoveUp)
            KoButton(onClick = { onMove(+1) }, label = stringResource(R.string.down), variant = KoButtonVariant.Text, enabled = canMoveDown)
            KoButton(onClick = onRemove, label = stringResource(R.string.delete_page_button), variant = KoButtonVariant.Text, enabled = canRemove)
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
        title = { Text(stringResource(R.string.rename_page)) },
        text = { KoTextField(value = name, onValueChange = { name = it }) },
        confirmButton = {
            KoButton(
                onClick = { onRename(name) },
                label = stringResource(R.string.rename),
                variant = KoButtonVariant.Primary,
                enabled = name.isNotBlank(),
            )
        },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}
