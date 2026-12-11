package io.github.woxakv.koreaderlauncher.presentation.settings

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
        KoSection("Home") {
            KoSwitchRow("Show the bar on Home", settings.showOnHome, onShowOnHomeChange)
        }
        KoSection("Tabs") {
            settings.order.forEachIndexed { index, tab ->
                if (index > 0) KoDivider()
                Column {
                    if (tab.hideable) {
                        KoSwitchRow(title = settings.label(tab), checked = settings.isShown(tab), onCheckedChange = { onShownChange(tab, it) })
                    } else {
                        KoRow(title = settings.label(tab))
                    }
                    Row(Modifier.padding(horizontal = KoSpacing.S)) {
                        KoButton(onClick = { renaming = tab }, label = "Rename", variant = KoButtonVariant.Text)
                        KoButton(onClick = { onMove(tab, -1) }, label = "Up", variant = KoButtonVariant.Text, enabled = index > 0)
                        KoButton(
                            onClick = { onMove(tab, +1) },
                            label = "Down",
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
            title = { Text("Rename ${tab.defaultLabel}") },
            text = {
                KoTextField(
                    value = name,
                    onValueChange = { name = it.take(NavBarSettings.MAX_LABEL_LENGTH) },
                    placeholder = tab.defaultLabel,
                )
            },
            confirmButton = {
                KoButton(
                    onClick = {
                        onRename(tab, name)
                        renaming = null
                    },
                    label = "Save",
                    variant = KoButtonVariant.Primary,
                )
            },
            dismissButton = { KoButton(onClick = { renaming = null }, label = "Cancel", variant = KoButtonVariant.Text) },
        )
    }
}
