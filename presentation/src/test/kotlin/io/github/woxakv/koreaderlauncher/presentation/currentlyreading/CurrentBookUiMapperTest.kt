package io.github.woxakv.koreaderlauncher.presentation.currentlyreading

import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import io.github.woxakv.koreaderlauncher.domain.model.CurrentBook
import io.github.woxakv.koreaderlauncher.domain.model.ReadingProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalDate
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class CurrentBookUiMapperTest {

    private val resources: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun `the reading lines are said in French in a French app`() {
        RuntimeEnvironment.setQualifiers("fr")
        Locale.setDefault(Locale.FRENCH)
        val ui = CurrentBook(
            title = "L'Attentat",
            author = "Yasmina Khadra",
            progress = ReadingProgress(currentPage = 176, totalPages = 364, totalReadTimeSeconds = 8688, totalReadPages = 148),
            estimatedSecondsRemaining = 11036L,
            coverImageBytes = null,
            bookContentUriString = null,
            estimatedFinishDays = 3,
        ).toUi(today = LocalDate.of(2026, 12, 11))

        assertEquals("48 % lu", ui.percentLabel(resources))
        assertEquals("Encore 3 h 3 min", ui.remainingLabel(resources))
        assertEquals("Fini vers le 14 déc.", ui.finishLabel(resources))
        assertEquals("Page 176 sur 364", ui.pageLabel(resources))
    }

    @Test
    fun `maps all fields including the open-in-KOReader URI`() {
        val book = CurrentBook(
            title = "L'Attentat",
            author = "Yasmina Khadra",
            progress = ReadingProgress(currentPage = 176, totalPages = 364, totalReadTimeSeconds = 8688, totalReadPages = 148),
            estimatedSecondsRemaining = 11036L,
            coverImageBytes = null,
            bookContentUriString = "content://test/Foo.epub",
        )

        val ui = book.toUi()

        assertEquals("L'Attentat", ui.title)
        assertEquals("Yasmina Khadra", ui.author)
        assertEquals("48% Read", ui.percentLabel(resources))
        assertEquals(176, ui.currentPage)
        assertEquals(364, ui.totalPages)
        assertEquals("3h 3m remaining", ui.remainingLabel(resources))
        assertEquals("content://test/Foo.epub", ui.openInKoreaderUri)
    }

    @Test
    fun `maps a missing content URI and estimate through as null`() {
        val book = CurrentBook(
            title = "L'Attentat",
            author = null,
            progress = ReadingProgress(currentPage = 176, totalPages = 364, totalReadTimeSeconds = 8688, totalReadPages = 148),
            estimatedSecondsRemaining = null,
            coverImageBytes = null,
            bookContentUriString = null,
        )

        val ui = book.toUi()

        assertNull(ui.author)
        assertEquals(176, ui.currentPage)
        assertEquals(364, ui.totalPages)
        assertNull(ui.openInKoreaderUri)
        assertNull(ui.remainingLabel(resources))
    }

    @Test
    fun `maps an access note through when present`() {
        val book = CurrentBook(
            title = "L'Attentat",
            author = "Yasmina Khadra",
            progress = ReadingProgress(currentPage = 176, totalPages = 364, totalReadTimeSeconds = 8688, totalReadPages = 148),
            estimatedSecondsRemaining = 11036L,
            coverImageBytes = null,
            bookContentUriString = null,
            bookAccessNote = "This book is stored inside KOReader's own private app folder.",
        )

        val ui = book.toUi()

        assertEquals(176, ui.currentPage)
        assertEquals(364, ui.totalPages)
        assertEquals("This book is stored inside KOReader's own private app folder.", ui.accessNote)
    }
}
