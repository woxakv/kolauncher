package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.navigation.label
import io.github.woxakv.koreaderlauncher.presentation.navigation.nameRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab

/**
 * The bottom navigation bar: whether Home shows it too, and each tab in order with Rename, Up and
 * Down. A tab with no data behind it (Stats and Vocabulary without the KOReader folder, Library
 * without a Books folder) stays out of the bar whatever its place here.
 */
@Composable
fun NavBarSettingsSection(
    settings: NavBarSettings,
    onShowOnHomeChange: (Boolean) -> Unit,
    onMove: (NavTab, Int) -> Unit,
    onShownChange: (NavTab, Boolean) -> Unit,
    onRename: (NavTab, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf<NavTab?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
        KoSection(stringResource(R.string.home)) {
            KoSwitchRow(stringResource(R.string.show_bar_on_home), settings.showOnHome, onShowOnHomeChange)
        }
        KoSection(stringResource(R.string.tabs)) {
            settings.order.forEachIndexed { index, tab ->
                if (index > 0) KoDivider()
                Column {
                    if (tab.hideable) {
                        KoSwitchRow(title = settings.label(tab), checked = settings.isShown(tab), onCheckedChange = { onShownChange(tab, it) })
                    } else {
                        KoRow(title = settings.label(tab))
                    }
                    Row(Modifier.padding(horizontal = KoSpacing.S)) {
                        KoButton(onClick = { renaming = tab }, label = stringResource(R.string.rename), variant = KoButtonVariant.Text)
                        KoButton(onClick = { onMove(tab, -1) }, label = stringResource(R.string.up), variant = KoButtonVariant.Text, enabled = index > 0)
                        KoButton(
                            onClick = { onMove(tab, +1) },
                            label = stringResource(R.string.down),
                            variant = KoButtonVariant.Text,
                            enabled = index < settings.order.lastIndex,
                        )
                    }
                }
            }
        }
    }

    renaming?.let { tab ->
        var name by remember(tab) { mutableStateOf(settings.names[tab].orEmpty()) }
        KoDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.rename_tab, stringResource(tab.nameRes))) },
            text = {
                KoTextField(
                    value = name,
                    onValueChange = { name = it.take(NavBarSettings.MAX_LABEL_LENGTH) },
                    placeholder = stringResource(tab.nameRes),
                )
            },
            confirmButton = {
                KoButton(
                    onClick = {
                        onRename(tab, name)
                        renaming = null
                    },
                    label = stringResource(R.string.save),
                    variant = KoButtonVariant.Primary,
                )
            },
            dismissButton = { KoButton(onClick = { renaming = null }, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
        )
    }
}
