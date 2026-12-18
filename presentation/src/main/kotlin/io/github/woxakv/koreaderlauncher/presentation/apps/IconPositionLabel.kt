package io.github.woxakv.koreaderlauncher.presentation.apps

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize

internal val IconPosition.label: String
    @Composable get() = when (this) {
        IconPosition.OFF -> stringResource(R.string.icons_off)
        IconPosition.LEFT -> stringResource(R.string.icons_left)
        IconPosition.RIGHT -> stringResource(R.string.icons_right)
        IconPosition.ONLY -> stringResource(R.string.icons_only)
    }

internal val ArrangementKind.label: String
    @Composable get() = when (this) {
        ArrangementKind.LIST -> stringResource(R.string.arrangement_list)
        ArrangementKind.GRID -> stringResource(R.string.arrangement_grid)
    }

internal val IconSize.label: String
    @Composable get() = when (this) {
        IconSize.SMALL -> stringResource(R.string.icon_size_small)
        IconSize.MEDIUM -> stringResource(R.string.icon_size_medium)
        IconSize.LARGE -> stringResource(R.string.icon_size_large)
        IconSize.EXTRA_LARGE -> stringResource(R.string.icon_size_extra_large)
    }

/** The side of the square an app icon is drawn in. */
internal val IconSize.dp: Dp
    get() = when (this) {
        IconSize.SMALL -> 24.dp
        IconSize.MEDIUM -> 32.dp
        IconSize.LARGE -> 48.dp
        IconSize.EXTRA_LARGE -> 64.dp
    }
