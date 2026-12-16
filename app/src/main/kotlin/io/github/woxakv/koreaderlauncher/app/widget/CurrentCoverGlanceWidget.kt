package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import io.github.woxakv.koreaderlauncher.app.MainActivity
import io.github.woxakv.koreaderlauncher.app.OpenBookActivity
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.error.isSetupIssue
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.presentation.currentlyreading.toUi
import io.github.woxakv.koreaderlauncher.presentation.widget.CurrentCoverWidgetContent

/** Current cover: the cover of the book Currently Reading shows, filling the widget. */
class CurrentCoverGlanceWidget(
    private val getCurrentBook: GetCurrentBookUseCase,
) : GlanceAppWidget() {

    // Exact, so the cover is drawn for the size the launcher really grants (see LocalSize).
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val result = runCatching { getCurrentBook() }.getOrNull()
        val book = (result as? Try.Success)?.value?.toUi()
        val failure = (result as? Try.Failure)?.error?.takeUnless { it.isSetupIssue() }

        provideReadingContent(context, ReadingWidgetKind.CURRENT_COVER) { _, _ ->
            CurrentCoverWidgetContent(
                book = book,
                onClick = actionStartActivity(
                    OpenBookActivity.intentFor(context, book) ?: Intent(context, MainActivity::class.java),
                ),
                emptyStateMessage = failure?.text(context.resources) ?: context.getString(R.string.open_to_set_up),
            )
        }
    }
}
