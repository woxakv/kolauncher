package io.github.woxakv.koreaderlauncher.presentation.navigation

/** Destinations an Intent from outside the app (a Reading widget tap) may open directly. */
private val DEEP_LINKABLE_DESTINATIONS = setOf(
    AppDestinations.STATS,
    AppDestinations.VOCABULARY,
    AppDestinations.SETTINGS,
    AppDestinations.READING_SOURCES,
    AppDestinations.LIBRARY,
)

/**
 * Where an Intent delivered to MainActivity should take the user. A Home
 * press carries no destination and must always return to the Page, even if
 * an earlier widget tap left the app on Stats. MainActivity is exported, so
 * any other value is ignored rather than handed to the NavController, which
 * would throw on an unknown route.
 */
fun destinationForIntent(requestedDestination: String?): String =
    requestedDestination?.takeIf { it in DEEP_LINKABLE_DESTINATIONS } ?: AppDestinations.PAGE

/**
 * One delivered Intent's navigation request. [id] makes every delivery
 * distinct, so pressing Home twice still re-runs navigation the second time.
 */
data class NavigationRequest(
    val destination: String,
    val id: Long,
    /** With the Vocabulary destination: the word whose detail page to open. */
    val word: String? = null,
    /** With the Library destination: the Stack to open, as a GroupBy name and the Stack's key. */
    val stackBy: String? = null,
    val stackKey: String? = null,
)
