package io.github.woxakv.koreaderlauncher.presentation.onboarding

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget

/**
 * One "N. {name} folder {qualifierSuffix}" section, shared by OnboardingScreen and
 * SettingsScreen (deliberate near-duplicate screens by design - see plan 015's Context
 * & decisions). The picker/re-grant button is *always* shown, relabeled
 * "Change {name} Folder" once granted rather than hidden once granted - Settings's fix
 * for this (a live-tuning correction from plan 012) is now the shared behavior for
 * both screens; don't regress back to hiding the button once granted.
 *
 * [qualifierSuffix] lets each screen keep its own heading convention: Onboarding
 * appends "(required)" / "(optional, ...)"; Settings appends nothing (a deliberate
 * choice from an earlier plan - those qualifiers "read oddly outside the onboarding
 * framing").
 */
@Composable
fun StorageGrantSection(
    index: Int,
    target: StorageTarget,
    name: String,
    qualifierSuffix: String?,
    granted: Boolean,
    hintUri: Uri?,
    onTreeSelected: (StorageTarget, String) -> Unit,
    modifier: Modifier = Modifier,
    // Null on Onboarding - there's nothing granted yet to remove there.
    // Settings passes a real handler so each grant can be revoked independently.
    onRevoke: ((StorageTarget) -> Unit)? = null,
) {
    Column(modifier = modifier) {
        val folderHeading = stringResource(R.string.folder_heading, index, name)
        val heading = if (qualifierSuffix != null) "$folderHeading $qualifierSuffix" else folderHeading
        Text(heading, style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        if (granted) {
            Text(stringResource(R.string.granted), style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
            Spacer(Modifier.height(KoSpacing.S))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FolderPickerButton(
                label = stringResource(if (granted) R.string.change_folder else R.string.choose_folder, name),
                onTreeSelected = { treeUriString -> onTreeSelected(target, treeUriString) },
                initialUri = hintUri,
            )
            if (granted && onRevoke != null) {
                KoButton(
                    onClick = { onRevoke(target) },
                    label = stringResource(R.string.remove),
                    variant = KoButtonVariant.Text,
                    modifier = Modifier.padding(start = KoSpacing.S),
                )
            }
        }
    }
}
