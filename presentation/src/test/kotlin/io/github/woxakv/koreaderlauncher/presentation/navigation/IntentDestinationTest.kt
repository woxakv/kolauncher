package io.github.woxakv.koreaderlauncher.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentDestinationTest {

    @Test
    fun `a Home press, which carries no destination, lands on the Page`() {
        assertEquals("page", destinationForIntent(requestedDestination = null))
    }

    @Test
    fun `a Reading widget's stats deep link lands on Stats`() {
        assertEquals("stats", destinationForIntent(requestedDestination = "stats"))
    }

    @Test
    fun `an unknown destination from another app lands on the Page instead of crashing navigation`() {
        assertEquals("page", destinationForIntent(requestedDestination = "nonsense"))
        assertEquals("page", destinationForIntent(requestedDestination = "onboarding"))
    }
}
