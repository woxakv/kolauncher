package io.github.woxakv.koreaderlauncher.presentation.apps

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition

internal val IconPosition.label: String
    @Composable get() = when (this) {
        IconPosition.OFF -> stringResource(R.string.icons_off)
        IconPosition.LEFT -> stringResource(R.string.icons_left)
        IconPosition.RIGHT -> stringResource(R.string.icons_right)
    }
