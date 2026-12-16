package io.github.woxakv.koreaderlauncher.presentation.nextinseries

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryNamePickerDialog
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryWidgetSettingsScreen
import io.github.woxakv.koreaderlauncher.presentation.page.OptionsRadioGroup
import io.github.woxakv.koreaderlauncher.presentation.page.SectionGap

private enum class Following { AUTOMATIC, ONE_SERIES }

/**
 * One Next in series widget's settings: automatic, or pinned to one series. Nothing is kept until
 * [onSave].
 */
@Composable
fun NextInSeriesSettingsScreen(
    settings: NextInSeriesSettings,
    names: LibraryNames,
    onChange: (NextInSeriesSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRescan: () -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val resources = LocalContext.current.resources
    LibraryWidgetSettingsScreen(stringResource(R.string.widget_next_in_series), onSave, onCancel, onRescan) {
        KoSection(stringResource(R.string.cover)) {
            KoSwitchRow(
                title = stringResource(R.string.show_cover),
                checked = settings.showCover,
                onCheckedChange = { onChange(settings.copy(showCover = it)) },
                supporting = stringResource(R.string.next_in_series_no_cover),
            )
        }
        SectionGap()
        OptionsRadioGroup(
            title = stringResource(R.string.group_series),
            options = Following.entries,
            selected = if (settings.series == null) Following.AUTOMATIC else Following.ONE_SERIES,
            label = { option ->
                when (option) {
                    Following.AUTOMATIC -> stringResource(R.string.follow_automatic)
                    Following.ONE_SERIES -> settings.series?.let { stringResource(R.string.follow_one_series_named, it) }
                        ?: stringResource(R.string.follow_one_series)
                }
            },
            onSelect = { option ->
                if (option == Following.AUTOMATIC) onChange(settings.copy(series = null)) else picking = true
            },
            enabled = { it == Following.AUTOMATIC || names.series.isNotEmpty() },
            reason = { if (it == Following.ONE_SERIES) names.noSeriesReason?.text(resources) else null },
        )
    }
    if (picking) {
        LibraryNamePickerDialog(
            title = stringResource(R.string.group_series),
            searchPlaceholder = stringResource(R.string.search_series),
            emptyText = stringResource(R.string.notice_no_series),
            names = names.series,
            onPick = {
                onChange(settings.copy(series = it))
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}
