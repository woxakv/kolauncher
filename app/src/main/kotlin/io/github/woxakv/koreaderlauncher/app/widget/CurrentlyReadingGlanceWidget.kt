package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.woxakv.koreaderlauncher.domain.library.CurrentlyReadingSettings
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.app.OpenBookActivity
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.error.isSetupIssue
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.CurrentBookUi
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.toUi
import io.github.woxakv.koreaderlauncher.presentation.widget.CurrentlyReadingWidgetContent


/**
 * The concrete GlanceAppWidget lives in :app (not :presentation) because it
 * needs actionStartActivity<MainActivity>(), and MainActivity lives here.
 */
class CurrentlyReadingGlanceWidget(
    private val getCurrentBook: GetCurrentBookUseCase,
) : GlanceAppWidget() {

    // Single (the default) composes once for one nominal size and lets the
    // host stretch the result, which left dead whitespace on launchers that
    // grant more room than the nominal size. Exact recomposes for the real
    // current size, so LocalSize (read in CurrentlyReadingWidgetContent to
    // scale the cover) reflects reality.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // getCurrentBook() already converts its own failures to Try.Failure,
        // but this stays defensive against anything unexpected (e.g. cover
        // bitmap decoding) so a bug here surfaces as the widget's normal
        // "not set up" fallback rather than leaving it frozen on stale data.
        val result = runCatching { getCurrentBook() }.getOrNull()
        val book = (result as? Try.Success)?.value?.toUi()
        // Only a genuinely never-configured error keeps the generic setup
        // prompt; every other failure surfaces its own message instead of
        // collapsing to that same misleading text (see KoreaderError.kt).
        val failure = (result as? Try.Failure)?.error?.takeUnless { it.isSetupIssue() }

        val settings = runCatching {
            getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, id).toCurrentlyReadingSettings()
        }.getOrDefault(CurrentlyReadingSettings())

        provideReadingContent(context, ReadingWidgetKind.CURRENTLY_READING) { _, _ ->
            CurrentlyReadingWidgetContent(
                book = book,
                coverSize = settings.coverSize,
                showCover = settings.showCover,
                onClick = actionStartActivity(tapIntent(context, book)),
                emptyStateMessage = failure?.text(context.resources) ?: context.getString(R.string.open_to_set_up),
            )
        }
    }

    /** Tapping the widget opens the book directly in KOReader when possible, else opens the app. */
    private fun tapIntent(context: Context, book: CurrentBookUi?): Intent =
        OpenBookActivity.intentFor(context, book)
            ?: Intent(context, MainActivity::class.java)
}
