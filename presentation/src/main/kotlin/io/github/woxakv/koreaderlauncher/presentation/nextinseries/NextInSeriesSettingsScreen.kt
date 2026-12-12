package io.github.woxakv.koreaderlauncher.presentation.nextinseries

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
    LibraryWidgetSettingsScreen("Next in series", onSave, onCancel, onRescan) {
        KoSection("Cover") {
            KoSwitchRow(
                title = "Show cover",
                checked = settings.showCover,
                onCheckedChange = { onChange(settings.copy(showCover = it)) },
                supporting = "Off shows only the series, title and author.",
            )
        }
        SectionGap()
        OptionsRadioGroup(
            title = "Series",
            options = Following.entries,
            selected = if (settings.series == null) Following.AUTOMATIC else Following.ONE_SERIES,
            label = { option ->
                when (option) {
                    Following.AUTOMATIC -> "Automatic: the series you are reading"
                    Following.ONE_SERIES -> settings.series?.let { "One series: $it" } ?: "One series"
                }
            },
            onSelect = { option ->
                if (option == Following.AUTOMATIC) onChange(settings.copy(series = null)) else picking = true
            },
            enabled = { it == Following.AUTOMATIC || names.series.isNotEmpty() },
            reason = { if (it == Following.ONE_SERIES) names.noSeriesReason else null },
        )
    }
    if (picking) {
        LibraryNamePickerDialog(
            title = "Series",
            searchPlaceholder = "Search series",
            emptyText = "No series found",
            names = names.series,
            onPick = {
                onChange(settings.copy(series = it))
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}
