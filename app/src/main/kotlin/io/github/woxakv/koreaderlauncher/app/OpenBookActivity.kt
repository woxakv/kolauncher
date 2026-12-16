package io.github.woxakv.koreaderlauncher.app

import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import io.github.woxakv.koreaderlauncher.R
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.StrictMode
import android.util.Log
import android.widget.Toast
import io.github.woxakv.koreaderlauncher.app.widget.WidgetUpdateScheduler
import io.github.woxakv.koreaderlauncher.domain.library.BookFormat
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentBookUi
import io.github.woxakv.koreaderlauncher.presentation.util.openInKoreaderIntent
import java.io.File
import java.io.FileNotFoundException

/**
 * Opens a book in KOReader at its saved page, then finishes. Invisible.
 *
 * KOReader only does that for a file:// URI; given content:// it shows its home screen. Android
 * refuses to let a file:// URI leave an app while StrictMode's file-URI check is on, and that
 * check also runs when a widget's PendingIntent is created, so the widget starts this activity
 * and the file:// intent is built and sent from here, with the check lifted for that one call.
 *
 * A Library widget's book ([libraryBookIntent]) that can't be opened gets a pop-up saying why.
 */
class OpenBookActivity : Activity() {

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra(EXTRA_PATH)
        val contentUri = intent.getStringExtra(EXTRA_CONTENT_URI)
        if (intent.getBooleanExtra(EXTRA_LIBRARY_BOOK, false)) {
            openLibraryBook(path, contentUri)
        } else if (!(path != null && openFile(path)) && contentUri != null) {
            // No KOReader found by package name: let Android pick an app for the document.
            start(openInKoreaderIntent(this, contentUri))
        }
        finish()
    }

    /** Library widgets are KOReader only, so there is no other app to fall back to. */
    private fun openLibraryBook(path: String?, contentUri: String?) {
        when {
            path == null || contentUri == null -> say(getString(R.string.cant_open_book))
            isGone(Uri.parse(contentUri)) -> {
                say(getString(R.string.book_no_longer_there))
                // So that its cover drops out.
                WidgetUpdateScheduler(applicationContext).requestLibraryRecheck()
            }
            koreaderPackage() == null -> say(getString(R.string.koreader_not_installed))
            !openFile(path) -> say(getString(R.string.koreader_couldnt_open))
        }
    }

    /** Only the document can tell: the app can't see the path itself. */
    private fun isGone(document: Uri): Boolean = try {
        contentResolver.openFileDescriptor(document, "r")?.close()
        false
    } catch (e: FileNotFoundException) {
        true
    } catch (e: IllegalArgumentException) {
        true
    } catch (e: SecurityException) {
        // Our access is gone, which says nothing about the file; KOReader has its own.
        Log.w("OpenBookActivity", "Can't check the book", e)
        false
    }

    private fun say(why: String) = Toast.makeText(applicationContext, why, Toast.LENGTH_SHORT).show()

    private fun openFile(path: String): Boolean {
        val koreader = koreaderPackage() ?: return false
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.fromFile(File(path)), mimeTypeFor(path))
            setPackage(koreader)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val policy = StrictMode.getVmPolicy()
        StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().build())
        return try {
            start(view)
        } finally {
            StrictMode.setVmPolicy(policy)
        }
    }

    private fun koreaderPackage(): String? =
        KOREADER_PACKAGES.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }

    private fun start(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        Log.w("OpenBookActivity", "No app could open the book", e)
        false
    }

    companion object {
        private const val EXTRA_PATH = "path"
        private const val EXTRA_CONTENT_URI = "content_uri"
        private const val EXTRA_LIBRARY_BOOK = "library_book"

        /** KOReader's package name differs by where it was installed from. */
        private val KOREADER_PACKAGES = listOf("org.koreader.launcher", "org.koreader.launcher.fdroid")

        /** The intent a Reading widget tap fires for [book], or null if there is nothing to open. */
        fun intentFor(context: Context, book: CurrentBookUi?): Intent? {
            if (book == null || (book.bookFilePath == null && book.openInKoreaderUri == null)) return null
            return intentFor(context, book.bookFilePath, book.openInKoreaderUri)
        }

        /** The intent a Library widget fires for one of its books. */
        fun libraryBookIntent(context: Context, book: WidgetTap.OpenBook): Intent =
            intentFor(context, book.path, book.contentUri)
                // Its own data: extras alone would let this PendingIntent and another Reading widget's
                // for the same book overwrite each other.
                .setData(Uri.fromParts("library-book", book.path, null))
                .putExtra(EXTRA_LIBRARY_BOOK, true)

        /** Opens the book at [path], or else the document at [contentUri]. One of the two is needed. */
        fun intentFor(context: Context, path: String?, contentUri: String?): Intent =
            Intent(context, OpenBookActivity::class.java).apply {
                // Distinct data per book keeps one book's PendingIntent from being reused for another.
                data = Uri.fromParts("book", path ?: contentUri, null)
                putExtra(EXTRA_PATH, path)
                putExtra(EXTRA_CONTENT_URI, contentUri)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        /** Currently Reading can also open kinds of file the Library doesn't list. */
        internal fun mimeTypeFor(path: String): String =
            BookFormat.of(path)?.mimeType ?: when (path.substringAfterLast('.').lowercase()) {
                "azw" -> BookFormat.MOBI.mimeType
                "txt" -> "text/plain"
                else -> BookFormat.EPUB.mimeType
            }
    }
}
