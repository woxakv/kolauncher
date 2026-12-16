package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/** The title of a Settings sub-page. */
@Composable
internal fun SettingsScreenTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
        color = LocalKoColors.current.ink,
        modifier = modifier,
    )
}

/** A sentence-case note under a card. */
@Composable
internal fun SettingsNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
        color = LocalKoColors.current.gray700,
        modifier = modifier.padding(top = KoSpacing.XS),
    )
}

/** The sections of one sub-page, [KoSpacing.L] apart. */
@Composable
internal fun SettingsSections(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.L), content = content)
}

/** One [KoRadioRow] per option with a [KoDivider] between them, for inside a KoSection. */
@Composable
internal fun <T> ColumnScope.ChoiceRows(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    options.forEachIndexed { index, option ->
        if (index > 0) KoDivider()
        KoRadioRow(title = label(option), selected = option == selected, onSelect = { onSelect(option) })
    }
}
