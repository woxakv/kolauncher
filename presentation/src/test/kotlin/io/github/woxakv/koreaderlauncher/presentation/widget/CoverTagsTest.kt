package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverTagsTest {
    @Test
    fun `tags that already fit under the book name are left alone`() {
        // A 60dp cover has 7.8dp tags; a 12sp title is bigger.
        assertEquals(1f, tagScaleFor(60.dp, 12f), 0.001f)
    }

    @Test
    fun `tags on a large cover are brought down to the size of the book name`() {
        // A 200dp cover would have 26dp tags; the 12sp title holds them to 12dp.
        val scale = tagScaleFor(200.dp, 12f)
        assertEquals(12f / 26f, scale, 0.001f)
        assertEquals(12f, COVER_TEXT_SIZE * 200f * scale, 0.001f)
    }

    @Test
    fun `a larger Reading text size lets the tags be larger`() {
        assertTrue(tagScaleFor(200.dp, 12f * 1.7f) > tagScaleFor(200.dp, 12f))
    }

    @Test
    fun `a Bookshelf with titled big covers scales its tags, small covers do not`() {
        val big = bookshelfTagScale(BookshelfSettings(layout = BookshelfLayout(1, 2)), DpSize(800.dp, 500.dp), 1f, 1f)
        val small = bookshelfTagScale(BookshelfSettings(layout = BookshelfLayout(1, 6)), DpSize(360.dp, 140.dp), 1f, 1f)
        assertTrue("big $big", big < 1f)
        assertEquals(1f, small, 0.001f)
    }

    @Test
    fun `the cover fits agree with the layout the widgets draw`() {
        val fit = bookshelfCoverFit(DpSize(400.dp, 300.dp), BookshelfLayout(1, 2), headingShown = false, barHeight = 0.dp, lineHeight = 18.dp)
        // Height bound: a 2:3 cover in 300 - 18 of height (no padding), 188dp, against the 200dp the two columns allow.
        assertEquals(188f, fit.width.value, 0.01f)
        assertTrue(fit.titled)
        val side = nextInSeriesCoverFit(DpSize(500.dp, 200.dp), 18.dp, hasStatus = false)
        assertTrue(side.detailsBeside)
    }
}
