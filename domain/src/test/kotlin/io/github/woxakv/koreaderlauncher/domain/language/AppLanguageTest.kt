package io.github.woxakv.koreaderlauncher.domain.language

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `a tag stands for its translation whatever the region`() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.ofTag("es-MX"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.ofTag("zh-Hans-CN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.ofTag("zh-SG"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.ofTag(AppLanguage.CHINESE_SIMPLIFIED.tag))
    }

    @Test
    fun `Traditional Chinese has no translation, so it follows the system`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.ofTag("zh-TW"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.ofTag("zh-Hant-CN"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.ofTag("zh-HK"))
    }
}
