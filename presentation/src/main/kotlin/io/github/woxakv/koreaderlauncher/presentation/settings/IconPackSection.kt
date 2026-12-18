package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.apps.IconPackApp
import io.github.woxakv.koreaderlauncher.presentation.apps.IconPacks

/** Advanced Appearance's Icons: None, or one of the installed Icon packs. */
@Composable
fun IconPackSection() {
    val viewModel: SettingsViewModel = hiltViewModel()
    val chosen by viewModel.iconPack.collectAsState()
    val context = LocalContext.current
    val installed = remember { IconPacks.installed(context) }
    // A chosen pack that was uninstalled stays listed, so the choice is visible and can be changed.
    val packs = if (chosen != null && installed.none { it.packageName == chosen }) {
        installed + IconPackApp(chosen!!, chosen!!)
    } else {
        installed
    }
    val grayscale by viewModel.grayscaleIcons.collectAsState()
    IconPackRows(packs, installed.map { it.packageName }.toSet(), chosen, viewModel::onIconPackChange, grayscale, viewModel::onGrayscaleIconsChange)
}

@Composable
private fun IconPackRows(
    packs: List<IconPackApp>,
    present: Set<String>,
    chosen: String?,
    onChoose: (String?) -> Unit,
    grayscale: Boolean,
    onGrayscaleChange: (Boolean) -> Unit,
) {
    Column {
        KoSection(stringResource(R.string.icon_pack_section)) {
            KoRadioRow(
                title = stringResource(R.string.icon_pack_none),
                selected = chosen == null,
                onSelect = { onChoose(null) },
            )
            packs.forEach { pack ->
                KoDivider()
                KoRadioRow(
                    title = if (pack.packageName in present) pack.label else stringResource(R.string.icon_pack_missing, pack.label),
                    selected = pack.packageName == chosen,
                    onSelect = { onChoose(pack.packageName) },
                )
            }
            if (packs.isEmpty()) {
                KoDivider()
                KoRow(title = stringResource(R.string.icon_pack_none_installed))
            }
        }
        SettingsNote(stringResource(R.string.icon_pack_note))
        KoSection(stringResource(R.string.grayscale_icons)) {
            KoSwitchRow(
                title = stringResource(R.string.grayscale_icons),
                checked = grayscale,
                onCheckedChange = onGrayscaleChange,
            )
        }
        SettingsNote(stringResource(R.string.grayscale_icons_note))
    }
}
