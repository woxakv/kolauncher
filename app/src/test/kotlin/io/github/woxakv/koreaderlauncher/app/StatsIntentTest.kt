package io.github.woxakv.koreaderlauncher.app

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.woxakv.koreaderlauncher.presentation.navigation.AppDestinations
import io.github.woxakv.koreaderlauncher.presentation.navigation.destinationForIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A Reading widget hosted on a Page fires the same PendingIntent as on any other launcher; the
 * singleTask home Activity receives it in onNewIntent and routes it to Stats.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class StatsIntentTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `a stats or heatmap tap reaches the running home Activity and opens Stats`() {
        val intent = MainActivity.statsIntent(context)

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
        assertEquals(AppDestinations.STATS, destinationForIntent(intent.getStringExtra(MainActivity.EXTRA_DESTINATION)))
    }
}
