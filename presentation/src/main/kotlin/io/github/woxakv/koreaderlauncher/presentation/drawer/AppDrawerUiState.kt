package io.github.woxakv.koreaderlauncher.presentation.drawer

import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.annotation.StringRes
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut

/** The app's own screens that appear in the drawer alongside installed apps. */
enum class DrawerScreen {
    LIBRARY,
    VOCABULARY,
    STATS,
    SETTINGS,
}

@get:StringRes
val DrawerScreen.nameRes: Int
    get() = when (this) {
        DrawerScreen.LIBRARY -> R.string.nav_library
        DrawerScreen.VOCABULARY -> R.string.nav_vocabulary
        DrawerScreen.STATS -> R.string.reading_stats
        DrawerScreen.SETTINGS -> R.string.settings
    }

/** One row of the app drawer. */
sealed interface DrawerEntry {
    val label: String
    val profile: ProfileType

    data class App(val app: InstalledApp) : DrawerEntry {
        override val label: String get() = app.label
        override val profile: ProfileType get() = app.profile
    }

    /** A shortcut another app pinned to the launcher, listed with its profile's apps. */
    data class Shortcut(val shortcut: PinnedShortcut) : DrawerEntry {
        override val label: String get() = shortcut.label
        override val profile: ProfileType get() = shortcut.profile
    }

    /** The app's own screens belong with the personal apps. */
    data class Screen(val screen: DrawerScreen, override val label: String = screen.name) : DrawerEntry {
        override val profile: ProfileType get() = ProfileType.PERSONAL
    }
}

/**
 * The drawer rows of one profile. [profile] is null if the system didn't
 * report it; otherwise its pause (work) or lock (Private Space) state.
 */
data class DrawerSection(
    val type: ProfileType,
    val profile: UserProfile?,
    val entries: List<DrawerEntry>,
)

data class AppDrawerUiState(
    val query: String = "",
    /** The profiles that have a tab, in order; empty (no tab row) with a single profile. */
    val tabs: List<ProfileType> = emptyList(),
    val selectedTab: ProfileType = ProfileType.PERSONAL,
    val sections: List<DrawerSection> = emptyList(),
    /** True while a query is searching every profile: the tab row is hidden and rows carry a profile badge. */
    val searchesAllProfiles: Boolean = false,
    val autoOpenKeyboard: Boolean = false,
    /** Where the list sits down the screen. */
    val verticalAlignment: VerticalAlignment = VerticalAlignment.TOP,
    val arrangement: Arrangement = Arrangement(),
) {
    /** Every row in display order, across sections. */
    val entries: List<DrawerEntry> get() = sections.flatMap { it.entries }
}

sealed interface AppDrawerEvent {
    /** An app was launched: leave the drawer so Home returns to the Page. */
    data object Close : AppDrawerEvent

    data class OpenScreen(val screen: DrawerScreen) : AppDrawerEvent
}
