package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoCard
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/**
 * Shown while a widget is picked up to move to another Page: swipe to the Page you want, then place
 * it there. [here] is true on the Page it came from, where there is nothing to place.
 */
@Composable
internal fun CarryBar(here: Boolean, onPlace: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    KoCard(modifier) {
        Column(Modifier.padding(KoSpacing.S)) {
            Text(
                if (here) stringResource(R.string.carry_elsewhere) else stringResource(R.string.carry_here),
                style = MaterialTheme.typography.styleFor(KoTextRole.Body),
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.S)) {
                if (!here) KoButton(onClick = onPlace, label = stringResource(R.string.place_here), variant = KoButtonVariant.Primary)
                KoButton(onClick = onCancel, label = stringResource(R.string.cancel), variant = KoButtonVariant.Secondary)
            }
        }
    }
}
