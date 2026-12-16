package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.domain.library.CoverSizeChoice
import io.github.woxakv.koreaderlauncher.domain.library.CurrentlyReadingSettings
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryWidgetSettingsScreen
import io.github.woxakv.koreaderlauncher.presentation.page.OptionsRadioGroup
import io.github.woxakv.koreaderlauncher.presentation.page.SectionGap

/** One Currently Reading widget's settings: its Cover size. Nothing is kept until [onSave]. */
@Composable
fun CurrentlyReadingSettingsScreen(
    settings: CurrentlyReadingSettings,
    onChange: (CurrentlyReadingSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    LibraryWidgetSettingsScreen(stringResource(R.string.widget_currently_reading), onSave, onCancel, onRescan = null) {
        KoSection(stringResource(R.string.cover)) {
            KoSwitchRow(
                title = stringResource(R.string.show_cover),
                checked = settings.showCover,
                onCheckedChange = { onChange(settings.copy(showCover = it)) },
                supporting = stringResource(R.string.currently_reading_no_cover),
            )
        }
        SectionGap()
        if (settings.showCover) OptionsRadioGroup(
            title = stringResource(R.string.cover_size_title),
            options = CoverSizeChoice.entries,
            selected = settings.coverSize,
            label = {
                when (it) {
                    CoverSizeChoice.AUTO -> stringResource(R.string.cover_size_auto_fit)
                    else -> it.label
                }
            },
            onSelect = { onChange(settings.copy(coverSize = it)) },
        )
    }
}
