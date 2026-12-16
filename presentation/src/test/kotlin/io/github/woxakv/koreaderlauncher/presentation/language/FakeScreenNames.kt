package io.github.woxakv.koreaderlauncher.presentation.language

import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.presentation.drawer.DrawerScreen

object FakeScreenNames : ScreenNames {
    override fun openScreen(tab: NavTab) = "Open " + tab.name.lowercase().replaceFirstChar { it.uppercase() }

    override fun drawerScreen(screen: DrawerScreen) = if (screen == DrawerScreen.STATS) "Reading stats" else "Vocabulary"

    override fun defaultFont() = "Default font"

    override fun appDrawer() = "App drawer"

    override fun textRole(role: TextRole) = role.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}
