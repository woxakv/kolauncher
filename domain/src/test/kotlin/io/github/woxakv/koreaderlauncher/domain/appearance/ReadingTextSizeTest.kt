package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingTextSizeTest {
    @Test
    fun `medium is the widgets' design sizes and the default`() {
        assertEquals(1f, ReadingTextSize.MEDIUM.factor)
        assertEquals(ReadingTextSize.MEDIUM, AppearanceSettings().readingTextSize)
    }

    @Test
    fun `sizes grow from small to extra large`() {
        val factors = ReadingTextSize.entries.map { it.factor }
        assertEquals(factors.sorted(), factors)
        assertTrue(factors.first() < 1f && factors.last() > 1f)
    }
}
