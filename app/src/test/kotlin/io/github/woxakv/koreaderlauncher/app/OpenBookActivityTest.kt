package io.github.woxakv.koreaderlauncher.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class OpenBookActivityTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = WorkManagerTestInitHelper.initializeTestWorkManager(context)

    /** A Library widget's tap on [file]; a file:// URI stands in for the document's. */
    private fun tap(file: File): Intent? {
        val tap = WidgetTap.OpenBook(file.path, Uri.fromFile(file).toString())
        val intent = OpenBookActivity.libraryBookIntent(context, tap)
        val activity = Robolectric.buildActivity(OpenBookActivity::class.java, intent).create().get()
        return shadowOf(activity).nextStartedActivity
    }

    private fun rechecks() = WorkManager.getInstance(context).getWorkInfosForUniqueWork("library_rescan").get().size

    @Test
    fun `a Library widget's tap and another widget's tap on the same book stay distinct`() {
        val book = WidgetTap.OpenBook("/storage/emulated/0/Books/One.epub", "content://one")

        val library = OpenBookActivity.libraryBookIntent(context, book)
        val other = OpenBookActivity.intentFor(context, book.path, book.contentUri)

        // What PendingIntent compares; extras are not part of it.
        assertFalse(library.filterEquals(other))
    }

    @Test
    fun `a book whose file is gone says so and has the Library checked again`() {
        val started = tap(File(folder.root, "Gone.epub"))

        assertNull(started)
        assertEquals("This book is no longer in your Books folder", ShadowToast.getTextOfLatestToast())
        assertEquals(1, rechecks())
    }

    @Test
    fun `without KOReader it says so, and opens nothing else`() {
        val started = tap(folder.newFile("Here.epub"))

        assertNull(started)
        assertEquals("KOReader is not installed", ShadowToast.getTextOfLatestToast())
        assertEquals(0, rechecks())
    }
}
