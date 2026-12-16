package io.github.woxakv.koreaderlauncher.presentation.drawer

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenu
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp

/** Apps hidden from the drawer, opened from Settings. Tapping one offers to unhide it. */
@Composable
fun HiddenAppsScreen(
    query: String,
    state: HiddenAppsUiState,
    onQueryChange: (String) -> Unit,
    onUnhide: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuFor by remember { mutableStateOf<InstalledApp?>(null) }

    Column(modifier = modifier) {
        Text(
            stringResource(R.string.hidden_apps),
            style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
            modifier = Modifier.padding(start = KoSpacing.M, top = KoSpacing.M, end = KoSpacing.M),
        )
        if (state.apps.isEmpty() && query.isBlank()) {
            Text(
                stringResource(R.string.no_hidden_apps),
                style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                modifier = Modifier.padding(KoSpacing.M),
            )
            return@Column
        }
        SearchableAppList(
            query = query,
            items = state.apps,
            label = { it.label },
            key = { it.id },
            onQueryChange = onQueryChange,
            onSubmit = {},
            onItemClick = { menuFor = it },
            onItemLongClick = { menuFor = it },
            rowMenu = { app ->
                KoMenu(expanded = app == menuFor, onDismissRequest = { menuFor = null }) {
                    KoMenuItem(
                        text = { Text(stringResource(R.string.unhide)) },
                        onClick = {
                            menuFor = null
                            onUnhide(app)
                        },
                    )
                }
            },
        )
    }
}
