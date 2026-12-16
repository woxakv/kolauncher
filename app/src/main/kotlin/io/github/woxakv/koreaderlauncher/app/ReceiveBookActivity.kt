package io.github.woxakv.koreaderlauncher.app

import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.R
import io.github.woxakv.koreaderlauncher.app.widget.WidgetUpdateScheduler
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveBookUseCase
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Takes a book another app shares to the launcher and saves it in the Books folder. Invisible; says
 * what happened in a short message. Shared to the launcher from the system share sheet.
 */
@AndroidEntryPoint
class ReceiveBookActivity : ComponentActivity() {

    @Inject
    lateinit var receiveBook: ReceiveBookUseCase

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The streams are opened now, while the share's read grant lasts, and copied in the application's
        // own scope: leaving this activity (Home, or a big file) must not cancel the copy or its message.
        val shared = sharedUris(intent).map { uri -> displayName(uri) to open(uri) }
        val app = applicationContext
        val receive = receiveBook
        // The activity's resources are in the App language on every Android version.
        val words = resources
        copyScope.launch {
            val results = shared.map { (name, stream) -> receive(name ?: "") { stream } }
            Handler(Looper.getMainLooper()).post { say(app, summary(words, results)) }
            if (results.any { it is ReceiveResult.Saved }) WidgetUpdateScheduler(app).requestLibraryRescan()
        }
        finish()
    }

    private fun open(uri: Uri) = runCatching { contentResolver.openInputStream(uri) }.getOrNull()

    @Suppress("DEPRECATION")
    private fun sharedUris(intent: Intent): List<Uri> = when (intent.action) {
        Intent.ACTION_SEND -> listOfNotNull(
            if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else intent.getParcelableExtra(Intent.EXTRA_STREAM),
        )
        Intent.ACTION_SEND_MULTIPLE ->
            if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            } else {
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            }
        else -> emptyList()
    }

    private fun displayName(uri: Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment

    private fun summary(words: Resources, results: List<ReceiveResult>): String {
        val saved = results.filterIsInstance<ReceiveResult.Saved>()
        return when {
            results.isEmpty() -> words.getString(R.string.receive_nothing)
            saved.size == 1 && results.size == 1 -> words.getString(R.string.receive_saved_one, saved.single().name)
            saved.isNotEmpty() -> words.getQuantityString(R.plurals.receive_saved_some, results.size, saved.size, results.size)
            results.any { it is ReceiveResult.NoBooksFolder } -> words.getString(R.string.receive_no_folder)
            results.any { it is ReceiveResult.NeedsWriteAccess } -> words.getString(R.string.receive_read_only)
            results.all { it is ReceiveResult.NotABook } -> words.getString(R.string.receive_not_a_book)
            else -> words.getString(R.string.receive_failed)
        }
    }

    private fun say(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    private companion object {
        /** Outlives the activity, which is finished at once. */
        val copyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
