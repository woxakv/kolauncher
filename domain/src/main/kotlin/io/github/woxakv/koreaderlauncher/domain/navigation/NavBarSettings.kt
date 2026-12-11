package io.github.woxakv.koreaderlauncher.domain.navigation

/** The screens the bottom navigation bar switches between. [HOME] is the Page. */
enum class NavTab(val defaultLabel: String, val hideable: Boolean = false) {
    HOME("Home"),
    LIBRARY("Library", hideable = true),
    STATS("Stats", hideable = true),
    VOCABULARY("Vocabulary", hideable = true),
    SETTINGS("Settings"),
}

/**
 * How the bottom navigation bar looks: whether it also shows on Home, the order of its tabs and any
 * names the user gave them. A tab still only appears when its screen has data (Stats and Vocabulary
 * need the KOReader folder, Library the Books folder).
 */
data class NavBarSettings(
    val showOnHome: Boolean = false,
    val order: List<NavTab> = NavTab.entries,
    /** Names the user typed; a tab without one uses [NavTab.defaultLabel]. */
    val names: Map<NavTab, String> = emptyMap(),
    /** Tabs left out of the bar; their screens stay reachable by gesture. Only [NavTab.hideable] ones count. */
    val hidden: Set<NavTab> = emptySet(),
) {
    fun isShown(tab: NavTab): Boolean = !tab.hideable || tab !in hidden

    fun withShown(tab: NavTab, shown: Boolean): NavBarSettings =
        if (!tab.hideable) this else copy(hidden = if (shown) hidden - tab else hidden + tab)

    fun label(tab: NavTab): String = names[tab]?.takeIf { it.isNotBlank() } ?: tab.defaultLabel

    /** [tab] moved [by] places (negative is earlier), staying within the bar. */
    fun moved(tab: NavTab, by: Int): NavBarSettings {
        val from = order.indexOf(tab)
        if (from < 0) return this
        val to = (from + by).coerceIn(0, order.lastIndex)
        if (to == from) return this
        val reordered = order.toMutableList().apply { removeAt(from); add(to, tab) }
        return copy(order = reordered)
    }

    /** [tab] named [name]; a blank name goes back to the default. */
    fun renamed(tab: NavTab, name: String): NavBarSettings {
        val trimmed = name.trim().replace('\n', ' ').take(MAX_LABEL_LENGTH)
        return copy(names = if (trimmed.isEmpty()) names - tab else names + (tab to trimmed))
    }

    companion object {
        const val MAX_LABEL_LENGTH = 16

        /** [order] without repeats, with any tab it left out added at the end, so no tab is ever lost. */
        fun normalisedOrder(order: List<NavTab>): List<NavTab> = order.distinct().let { kept ->
            kept + NavTab.entries.filterNot { it in kept }
        }
    }
}
