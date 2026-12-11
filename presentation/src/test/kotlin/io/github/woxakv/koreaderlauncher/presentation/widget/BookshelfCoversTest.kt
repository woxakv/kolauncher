package io.github.woxakv.koreaderlauncher.presentation.widget

import org.junit.Assert.assertTrue
import org.junit.Test

class BookshelfCoversTest {
    @Test
    fun `32 covers stay within half of a widget's bitmap memory`() {
        val width = 1080
        val height = 600

        val size = coverSize(width, height, covers = 32)

        assertTrue(32L * 4 * size.width * size.height <= 3L * width * height)
    }
}
