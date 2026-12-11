package io.github.woxakv.koreaderlauncher.presentation.drawer

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchableAppListKeysTest {

    @Test
    fun `keys are strings so LazyColumn can save them in a Bundle`() {
        val appKey: Any = rowKey(AppId("org.koreader.launcher", "Main", 0L))
        val headerKey: Any = sectionHeaderKey(Unit)
        assertTrue(appKey is String)
        assertTrue(headerKey is String)
    }

    @Test
    fun `a section header never collides with a row`() {
        assertNotEquals(sectionHeaderKey("WORK"), rowKey("WORK"))
    }

    @Test
    fun `the same app in two profiles gets two keys`() {
        assertNotEquals(
            rowKey(AppId("org.koreader.launcher", "Main", 0L)),
            rowKey(AppId("org.koreader.launcher", "Main", 10L)),
        )
    }
}
