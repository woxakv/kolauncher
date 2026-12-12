package io.github.woxakv.koreaderlauncher.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrentlyReadingCoverTest {
    @Test
    fun `a small widget keeps the cover it always had`() {
        for (size in CoverSizeChoice.entries) {
            val box = CurrentlyReadingCover.box(250f, 100f, size)
            assertEquals(84f, box.heightDp, 0.01f)
            assertEquals(56f, box.widthDp, 0.01f)
        }
    }

    @Test
    fun `on a tall widget each step is bigger than the last`() {
        val heights = CoverSizeChoice.entries.map { CurrentlyReadingCover.box(800f, 400f, it).heightDp }
        assertEquals(heights.sorted(), heights)
        assertTrue(heights[0] < heights[1] && heights[1] < heights[2])
    }

    @Test
    fun `extra large fills the height inside the padding`() {
        val box = CurrentlyReadingCover.box(900f, 400f, CoverSizeChoice.EXTRA_LARGE)
        assertEquals(376f, box.heightDp, 0.01f)
    }

    @Test
    fun `the cover stays 2 to 3 and leaves room for the text`() {
        val box = CurrentlyReadingCover.box(300f, 600f, CoverSizeChoice.EXTRA_LARGE)
        assertEquals(box.heightDp * 2f / 3f, box.widthDp, 0.01f)
        assertTrue(box.widthDp <= 300f * CurrentlyReadingCover.MAX_WIDTH_SHARE + 0.01f)
    }

    @Test
    fun `auto grows past the old 1 6x cap`() {
        assertTrue(CurrentlyReadingCover.box(900f, 400f, CoverSizeChoice.AUTO).heightDp > 84f * 1.6f)
    }
}
