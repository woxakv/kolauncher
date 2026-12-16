package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFullScreenDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoCard
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import androidx.compose.material3.MaterialTheme
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.presentation.drawer.SearchableAppList

/** Long-press on an empty cell: what can be added there, and the way to Settings. */
@Composable
internal fun PageMenuDialog(
    onAddWidget: () -> Unit,
    onAddPage: () -> Unit,
    onOpenPageSettings: () -> Unit,
    onOpenLibrary: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.page_options)) },
        text = {
            KoCard {
                KoRow(title = stringResource(R.string.add_widget), onClick = onAddWidget)
                KoDivider()
                KoRow(title = stringResource(R.string.add_page), onClick = onAddPage)
                KoDivider()
                KoRow(title = stringResource(R.string.page_settings), onClick = onOpenPageSettings)
                KoDivider()
                if (onOpenLibrary != null) {
                    KoRow(title = stringResource(R.string.nav_library), onClick = onOpenLibrary)
                    KoDivider()
                }
                KoRow(title = stringResource(R.string.settings), onClick = onOpenSettings)
            }
        },
        confirmButton = {},
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}

/**
 * Full-screen app picker over the Page. [onPick] gets null for "no app" ([noAppLabel]), such as a
 * Clock falling back to the system alarm screen.
 */
@Composable
internal fun AppPickerDialog(
    title: String,
    noAppLabel: String,
    onPick: (AppId?) -> Unit,
    onDismiss: () -> Unit,
    viewModel: AppPickerViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onQueryChange("") }

    KoFullScreenDialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
                ) {
                    Text(title, style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
                    KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text)
                }
                KoButton(
                    onClick = { onPick(null) },
                    label = noAppLabel,
                    modifier = Modifier.padding(horizontal = KoSpacing.M),
                )
                SearchableAppList(
                    query = query,
                    items = apps,
                    label = { it.label },
                    key = { it.id },
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = { apps.firstOrNull()?.let { onPick(it.id) } },
                    onItemClick = { onPick(it.id) },
                )
            }
        }
    }
}
