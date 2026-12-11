package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class DrawnContentTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val drawn = DrawnContent(context)

    @Test
    fun `a widget differs until it has drawn that content, also after a restart`() {
        assertTrue(drawn.differs(7, "two books"))

        drawn.record(7, "two books")

        assertFalse(DrawnContent(context).differs(7, "two books"))
        assertTrue(drawn.differs(7, "three books"))
        assertTrue(drawn.differs(8, "two books"))
    }

    @Test
    fun `a removed widget is forgotten`() {
        drawn.record(7, "two books")

        drawn.forget(7)

        assertTrue(drawn.differs(7, "two books"))
    }
}
