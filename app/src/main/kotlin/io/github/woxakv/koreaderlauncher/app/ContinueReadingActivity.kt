package io.github.woxakv.koreaderlauncher.app

import io.github.woxakv.koreaderlauncher.R
import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.toUi
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Opens the book KOReader has open, at its saved page, from a launcher shortcut or the Quick
 * Settings tile. Invisible. With no book to continue it says so and does nothing else.
 */
@AndroidEntryPoint
class ContinueReadingActivity : ComponentActivity() {

    @Inject
    lateinit var getCurrentBook: GetCurrentBookUseCase

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            val book = (runCatching { getCurrentBook() }.getOrNull() as? Try.Success)?.value?.toUi()
            val open = OpenBookActivity.intentFor(applicationContext, book)
            if (open == null) {
                Toast.makeText(applicationContext, getString(R.string.no_book_to_continue), Toast.LENGTH_SHORT).show()
            } else {
                startActivity(open)
            }
            finish()
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, ContinueReadingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
