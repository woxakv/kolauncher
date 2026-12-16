package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/** The quiet empty state of a screen that reads the KOReader library, with no folder chosen. */
@Composable
fun KoreaderFolderNeeded(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(KoSpacing.L), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.koreader_folder_needed),
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            textAlign = TextAlign.Center,
        )
    }
}
