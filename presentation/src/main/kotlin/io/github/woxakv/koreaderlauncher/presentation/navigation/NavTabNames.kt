package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.presentation.R

/** A tab's own name, used unless the user typed one. */
@get:StringRes
val NavTab.nameRes: Int
    get() = when (this) {
        NavTab.HOME -> R.string.nav_home
        NavTab.LIBRARY -> R.string.nav_library
        NavTab.STATS -> R.string.nav_stats
        NavTab.VOCABULARY -> R.string.nav_vocabulary
        NavTab.SETTINGS -> R.string.settings
    }

@Composable
fun NavBarSettings.label(tab: NavTab): String = customName(tab) ?: stringResource(tab.nameRes)
