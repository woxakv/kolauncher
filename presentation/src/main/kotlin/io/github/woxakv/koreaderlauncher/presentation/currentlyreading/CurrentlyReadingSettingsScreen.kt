package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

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
    LibraryWidgetSettingsScreen("Currently Reading", onSave, onCancel, onRescan = null) {
        KoSection("Cover") {
            KoSwitchRow(
                title = "Show cover",
                checked = settings.showCover,
                onCheckedChange = { onChange(settings.copy(showCover = it)) },
                supporting = "Off shows only the title, author and progress.",
            )
        }
        SectionGap()
        if (settings.showCover) OptionsRadioGroup(
            title = "Cover size",
            options = CoverSizeChoice.entries,
            selected = settings.coverSize,
            label = {
                when (it) {
                    CoverSizeChoice.AUTO -> "Auto: fits the widget"
                    else -> it.label
                }
            },
            onSelect = { onChange(settings.copy(coverSize = it)) },
        )
    }
}
