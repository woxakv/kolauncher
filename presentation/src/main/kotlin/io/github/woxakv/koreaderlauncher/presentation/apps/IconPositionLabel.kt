package io.github.woxakv.koreaderlauncher.presentation.apps

import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition

internal val IconPosition.label: String
    get() = when (this) {
        IconPosition.OFF -> "Off"
        IconPosition.LEFT -> "Left of the name"
        IconPosition.RIGHT -> "Right of the name"
    }
