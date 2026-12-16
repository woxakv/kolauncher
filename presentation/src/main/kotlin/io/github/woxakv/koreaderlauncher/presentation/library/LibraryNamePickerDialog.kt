package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFullScreenDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.apps.searchByLabel
import io.github.woxakv.koreaderlauncher.domain.library.LibraryName
import io.github.woxakv.koreaderlauncher.presentation.drawer.SearchableAppList

/**
 * Picks one author or series of the Library from a searchable list with book counts. [names] may
 * grow while it is open, as the Library is scanned.
 */
@Composable
fun LibraryNamePickerDialog(
    title: String,
    searchPlaceholder: String,
    emptyText: String,
    names: List<LibraryName>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matching = searchByLabel(names, query) { it.name }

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
                if (names.isEmpty()) {
                    Text(
                        emptyText,
                        style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                        modifier = Modifier.padding(KoSpacing.M),
                    )
                } else {
                    SearchableAppList(
                        query = query,
                        items = matching,
                        label = { "${it.name} (${it.bookCount})" },
                        key = { it.name },
                        onQueryChange = { query = it },
                        onSubmit = { matching.firstOrNull()?.let { onPick(it.name) } },
                        onItemClick = { onPick(it.name) },
                        searchPlaceholder = searchPlaceholder,
                    )
                }
            }
        }
    }
}
