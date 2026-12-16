package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.designsystem.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing

/**
 * The Page edit bar: a [KoCard] holding Options, Remove, Settings and Done. Done is the one
 * [KoButtonVariant.Primary] button, the rest are Text buttons. The caller places it
 * (top or bottom, away from the resize handle) and insets it from the screen edges.
 */
@Composable
fun KoEditBar(
    onOptions: () -> Unit,
    onRemove: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KoCard(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(KoSpacing.XS),
            horizontalArrangement = Arrangement.spacedBy(KoSpacing.XS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditBarAction(stringResource(R.string.ko_options), KoButtonVariant.Text, onOptions, Modifier.weight(1f))
            EditBarAction(stringResource(R.string.ko_remove), KoButtonVariant.Text, onRemove, Modifier.weight(1f))
            EditBarAction(stringResource(R.string.ko_settings), KoButtonVariant.Text, onOpenSettings, Modifier.weight(1f))
            EditBarAction(stringResource(R.string.ko_done), KoButtonVariant.Primary, onDone, Modifier.weight(1f))
        }
    }
}

@Composable
private fun EditBarAction(label: String, variant: KoButtonVariant, onClick: () -> Unit, modifier: Modifier) {
    KoButton(
        onClick = onClick,
        label = label,
        modifier = modifier,
        variant = variant,
        contentPadding = PaddingValues(horizontal = KoSpacing.XS),
        maxLines = 1,
    )
}
