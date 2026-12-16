package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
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
        SettingsScreenTitle(stringResource(R.string.gestures))
        KoSection(stringResource(R.string.swipes)) {
            SwipeTargetRow(
                title = stringResource(R.string.swipe_left_last),
                label = state.swipeLeftLabel,
                onChoose = { picking = SwipeSide.LEFT },
                onTurnOff = { viewModel.onSwipeTargetChosen(SwipeSide.LEFT, null) },
            )
            KoDivider()
            SwipeTargetRow(
                title = stringResource(R.string.swipe_right_first),
                label = state.swipeRightLabel,
                onChoose = { picking = SwipeSide.RIGHT },
                onTurnOff = { viewModel.onSwipeTargetChosen(SwipeSide.RIGHT, null) },
            )
        }

        KoSection(stringResource(R.string.swipe_down)) {
            ChoiceRows(
                options = SwipeDownAction.entries,
                selected = state.swipeDown,
                label = { stringResource(it.labelRes) },
                onSelect = viewModel::onSwipeDownChange,
            )
        }

        KoSection(stringResource(R.string.volume_keys)) {
            KoSwitchRow(
                title = stringResource(R.string.volume_turn_pages),
                supporting = stringResource(R.string.volume_turn_pages_note),
                checked = state.volumeKeys,
                onCheckedChange = viewModel::onVolumeKeysChange,
            )
            if (state.volumeKeys) {
                KoDivider()
                KoSwitchRow(
                    title = stringResource(R.string.volume_reverse),
                    supporting = stringResource(R.string.volume_reverse_note),
                    checked = state.volumeKeysReversed,
                    onCheckedChange = viewModel::onVolumeKeysReversedChange,
                )
            }
        }

        KoSection(stringResource(R.string.screen)) {
            KoSwitchRow(
                title = stringResource(R.string.double_tap_lock),
                checked = state.doubleTapToLock,
                onCheckedChange = viewModel::onDoubleTapToLockChange,
            )
            if (state.doubleTapToLock && !state.lockPermissionGranted) {
                KoDivider()
                KoRow(
                    title = stringResource(R.string.permission_needed),
                    supporting = stringResource(lockPermissionHint),
                    trailing = {
                        KoButton(onClick = viewModel::onRequestLockPermission, label = stringResource(R.string.grant_permission))
                    },
                )
            }
            KoDivider()
            KoSwitchRow(
                title = stringResource(R.string.show_status_bar),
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

private val lockPermissionHint: Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) R.string.lock_hint_accessibility else R.string.lock_hint_admin

@Composable
private fun SwipeTargetRow(title: String, label: String?, onChoose: () -> Unit, onTurnOff: () -> Unit) {
    KoRow(
        title = title,
        supporting = label ?: stringResource(R.string.off),
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.XS)) {
                if (label != null) KoButton(onClick = onTurnOff, label = stringResource(R.string.turn_off), variant = KoButtonVariant.Text)
                KoButton(onClick = onChoose, label = stringResource(R.string.choose))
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
                    Text(stringResource(R.string.swipe_opens), style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
                    KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text)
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

private val SwipeDownAction.labelRes: Int
    get() = when (this) {
        SwipeDownAction.NOTIFICATIONS -> R.string.swipe_notifications
        SwipeDownAction.SEARCH -> R.string.swipe_search
        SwipeDownAction.NOTHING -> R.string.swipe_nothing
    }
