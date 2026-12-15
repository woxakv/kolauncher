package io.github.woxakv.koreaderlauncher.presentation.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFullScreenDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.presentation.drawer.SearchableAppList
import androidx.compose.material3.MaterialTheme

/**
 * Gesture and status bar settings: what swiping left on the last Page or right on the first
 * opens, what swiping down does, double-tap to lock, and whether the status bar shows.
 */
@Composable
fun GestureSettingsSection(
    modifier: Modifier = Modifier,
    viewModel: GestureSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf<SwipeSide?>(null) }

    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }

    SettingsSections(modifier) {
        SettingsScreenTitle("Gestures")
        KoSection("Swipes") {
            SwipeTargetRow(
                title = "Swipe left on the last Page",
                label = state.swipeLeftLabel,
                onChoose = { picking = SwipeSide.LEFT },
                onTurnOff = { viewModel.onSwipeTargetChosen(SwipeSide.LEFT, null) },
            )
            KoDivider()
            SwipeTargetRow(
                title = "Swipe right on the first Page",
                label = state.swipeRightLabel,
                onChoose = { picking = SwipeSide.RIGHT },
                onTurnOff = { viewModel.onSwipeTargetChosen(SwipeSide.RIGHT, null) },
            )
        }

        KoSection("Swipe Down") {
            ChoiceRows(
                options = SwipeDownAction.entries,
                selected = state.swipeDown,
                label = { it.label },
                onSelect = viewModel::onSwipeDownChange,
            )
        }

        KoSection("Volume keys") {
            KoSwitchRow(
                title = "Turn pages with the volume keys",
                supporting = "Volume down goes forward, volume up goes back. While KoLauncher is in front the keys no longer change the volume.",
                checked = state.volumeKeys,
                onCheckedChange = viewModel::onVolumeKeysChange,
            )
            if (state.volumeKeys) {
                KoDivider()
                KoSwitchRow(
                    title = "Reverse the volume keys",
                    supporting = "Volume up goes forward instead.",
                    checked = state.volumeKeysReversed,
                    onCheckedChange = viewModel::onVolumeKeysReversedChange,
                )
            }
        }

        KoSection("Screen") {
            KoSwitchRow(
                title = "Double-tap to lock the screen",
                checked = state.doubleTapToLock,
                onCheckedChange = viewModel::onDoubleTapToLockChange,
            )
            if (state.doubleTapToLock && !state.lockPermissionGranted) {
                KoDivider()
                KoRow(
                    title = "Permission needed",
                    supporting = lockPermissionHint,
                    trailing = {
                        KoButton(onClick = viewModel::onRequestLockPermission, label = "Grant Permission")
                    },
                )
            }
            KoDivider()
            KoSwitchRow(
                title = "Show the status bar",
                checked = state.showStatusBar,
                onCheckedChange = viewModel::onShowStatusBarChange,
            )
        }
    }

    picking?.let { side ->
        GestureTargetPickerDialog(
            onPick = { target ->
                picking = null
                viewModel.onSwipeTargetChosen(side, target)
            },
            onDismiss = { picking = null },
        )
    }
}

private val lockPermissionHint: String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        "Turn on KoLauncher in Accessibility settings. It is used only to lock the screen."
    } else {
        "Allow KoLauncher as a device admin. It is used only to lock the screen."
    }

@Composable
private fun SwipeTargetRow(title: String, label: String?, onChoose: () -> Unit, onTurnOff: () -> Unit) {
    KoRow(
        title = title,
        supporting = label ?: "Off",
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.XS)) {
                if (label != null) KoButton(onClick = onTurnOff, label = "Turn Off", variant = KoButtonVariant.Text)
                KoButton(onClick = onChoose, label = "Choose")
            }
        },
    )
}

/** Full-screen picker of every visible app and pinned shortcut. */
@Composable
private fun GestureTargetPickerDialog(
    onPick: (GestureTarget) -> Unit,
    onDismiss: () -> Unit,
    viewModel: GestureTargetPickerViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onQueryChange("") }

    KoFullScreenDialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
                ) {
                    Text("Swipe Opens", style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
                    KoButton(onClick = onDismiss, label = "Cancel", variant = KoButtonVariant.Text)
                }
                SearchableAppList(
                    query = query,
                    items = options,
                    label = { it.label },
                    key = { it.key },
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = { options.firstOrNull()?.let { onPick(it.target) } },
                    onItemClick = { onPick(it.target) },
                )
            }
        }
    }
}

private val SwipeDownAction.label: String
    get() = when (this) {
        SwipeDownAction.NOTIFICATIONS -> "Open notifications"
        SwipeDownAction.SEARCH -> "Open search"
        SwipeDownAction.NOTHING -> "Nothing"
    }
