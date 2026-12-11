package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTabs
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab

/** The screens the bottom bar switches between. */
enum class HubTab(val route: String) {
    HOME(AppDestinations.PAGE),
    LIBRARY(AppDestinations.LIBRARY),
    STATS(AppDestinations.STATS),
    VOCABULARY(AppDestinations.VOCABULARY),
    SETTINGS(AppDestinations.SETTINGS),
}

/**
 * [content] above the bottom bar: a [KoTabs] row under a divider, left out when [showTabs] is
 * false (no KOReader folder: Settings is then the only screen the bar would reach). It has no ripple or sliding
 * indicator, which would only smear on e-ink.
 */
@Composable
fun HubScaffold(
    selected: HubTab,
    onSelect: (HubTab) -> Unit,
    showTabs: Boolean = true,
    content: @Composable () -> Unit,
) {
    val booksAccess = hiltViewModel<BooksAccessViewModel>()
    // Read again on each visit, so a Books folder chosen in Settings shows its tab on coming back.
    LaunchedEffect(selected) { booksAccess.refresh() }
    val books by booksAccess.granted.collectAsState()
    val navBar by hiltViewModel<NavBarViewModel>().settings.collectAsState()
    // Settings is always there; Vocabulary and Stats need the KOReader folder, the Library the Books folder.
    val tabs = navBar.order.filter { navBar.isShown(it) || it == NavTab.valueOf(selected.name) }.map { HubTab.valueOf(it.name) }.filter {
        when (it) {
            HubTab.HOME, HubTab.SETTINGS -> true
            HubTab.LIBRARY -> books == true
            else -> showTabs
        }
    }
    // Home shows the bar only when the user turned that on.
    val barShown = tabs.size > 1 && (selected != HubTab.HOME || navBar.showOnHome)
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        if (barShown) {
            KoDivider()
            KoTabs(
                labels = tabs.map { navBar.label(NavTab.valueOf(it.name)) },
                selectedIndex = tabs.indexOf(selected).coerceAtLeast(0),
                onSelect = { onSelect(tabs[it]) },
            )
        }
    }
}
