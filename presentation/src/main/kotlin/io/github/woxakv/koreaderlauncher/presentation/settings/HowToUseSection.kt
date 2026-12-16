package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/**
 * A guide to the whole launcher: what it is, how Home and the app drawer work, and how to set it
 * up with or without KOReader. Each step that is done in Settings links to its page. It has no
 * settings of its own.
 */
@Composable
fun HowToUseSection(
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSections(modifier) {
        SettingsScreenTitle(stringResource(R.string.how_to_title))
        SettingsNote(stringResource(R.string.how_to_intro))
        KoSection(stringResource(R.string.how_get_started)) {
            Step(
                title = stringResource(R.string.how_home_app),
                supporting = stringResource(R.string.how_home_app_note),            )
            KoDivider()
            Step(
                title = stringResource(R.string.how_calm),
                supporting = stringResource(R.string.how_calm_note),                onClick = { onOpenSection(SettingsSection.APPEARANCE) },
            )
        }
        KoSection(stringResource(R.string.home)) {
            Step(
                title = stringResource(R.string.how_pages),
                supporting = stringResource(R.string.how_pages_note),                onClick = { onOpenSection(SettingsSection.PAGES) },
            )
            KoDivider()
            Step(
                title = stringResource(R.string.gestures),
                supporting = stringResource(R.string.gestures_note),                onClick = { onOpenSection(SettingsSection.GESTURES) },
            )
        }
        KoSection(stringResource(R.string.how_app_drawer)) {
            Step(
                title = stringResource(R.string.how_find_app),
                supporting = stringResource(R.string.how_find_app_note),                onClick = { onOpenSection(SettingsSection.APP_DRAWER) },
            )
        }
        KoSection(stringResource(R.string.how_with_koreader)) {
            Step(
                title = stringResource(R.string.how_show_reading),
                supporting = stringResource(R.string.how_show_reading_note),                onClick = { onOpenSection(SettingsSection.SOURCES) },
            )
        }
        KoSection(stringResource(R.string.how_without_koreader)) {
            Step(
                title = stringResource(R.string.how_minimal),
                supporting = stringResource(R.string.how_minimal_note),            )
        }
        KoSection(stringResource(R.string.how_keep)) {
            Step(
                title = stringResource(R.string.how_back_up),
                supporting = stringResource(R.string.how_back_up_note),                onClick = { onOpenSection(SettingsSection.BACKUP) },
            )
        }
    }
}

@Composable
private fun Step(title: String, supporting: String, onClick: (() -> Unit)? = null) {
    KoRow(
        title = title,
        supporting = supporting,
        onClick = onClick,
        trailing = onClick?.let {
            {
                Text(
                    "›",
                    style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
                    color = LocalKoColors.current.gray700,
                )
            }
        },
    )
}
