package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/**
 * The frame of a Reading widget's settings screen: its [title] with Cancel and Save, then the
 * widget's own [settings] and, with [onRescan], "Rescan Library" (a widget that shows no Library has none).
 */
@Composable
fun LibraryWidgetSettingsScreen(
    title: String,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRescan: (() -> Unit)?,
    settings: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        ) {
            Text(title, style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
            Row {
                KoButton(onClick = onCancel, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text)
                KoButton(onClick = onSave, label = stringResource(R.string.save), variant = KoButtonVariant.Primary)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        ) {
            settings()
            LocalAdvancedAppearance.current?.let { advanced ->
                Spacer(Modifier.height(KoSpacing.M))
                advanced()
            }
            if (onRescan != null) {
                Spacer(Modifier.height(KoSpacing.M))
                RescanLibrary(onRescan)
            }
        }
    }
}

/** Takes effect at once, whether the settings are then saved or not. */
@Composable
private fun RescanLibrary(onRescan: () -> Unit) {
    var asked by remember { mutableStateOf(false) }
    KoButton(
        onClick = {
            asked = true
            onRescan()
        },
        label = stringResource(R.string.rescan_library),
        enabled = !asked,
        variant = KoButtonVariant.Secondary,
    )
    if (asked) {
        Text(stringResource(R.string.rescanning), style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
    }
}
