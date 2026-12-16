package io.github.woxakv.koreaderlauncher.app.widget

import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.Preferences
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfView
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import io.github.woxakv.koreaderlauncher.presentation.widget.BookshelfUi
import io.github.woxakv.koreaderlauncher.presentation.widget.BookshelfWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.CoverSize
import io.github.woxakv.koreaderlauncher.presentation.widget.bookshelfTagScale
import androidx.compose.ui.unit.DpSize
import io.github.woxakv.koreaderlauncher.presentation.widget.toUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach

class BookshelfGlanceWidget(
    private val getBookshelf: GetBookshelfUseCase,
) : LibraryGlanceWidget<BookshelfSettings, BookshelfView, BookshelfUi>() {

    override val kind = ReadingWidgetKind.BOOKSHELF

    override val settingsActivity = BookshelfConfigureActivity::class.java

    override fun settingsFrom(state: Preferences) = state.toBookshelfSettings()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun views(settings: BookshelfSettings, appWidgetId: Int): Flow<BookshelfView> =
        BookshelfSets.of(appWidgetId).flatMapLatest { set ->
            getBookshelf(settings, set).onEach { view ->
                // The set was held within what the Library has: keep that, so the shelf does not
                // jump back when the Library grows again.
                if (view is BookshelfView.Books && view.set != set) BookshelfSets.show(appWidgetId, view.set)
            }
        }

    override fun emptyView(message: LibraryMessage) = BookshelfView.Empty(message)

    override fun tagScale(settings: BookshelfSettings, size: DpSize, textScale: Float, fontScale: Float) =
        bookshelfTagScale(settings, size, textScale, fontScale)

    override fun coverCount(settings: BookshelfSettings) = settings.shownLayout.slots

    override fun toUi(resources: Resources, view: BookshelfView, size: CoverSize, dark: Boolean, accent: Int?) = view.toUi(resources, size, dark, accent)

    override fun signature(settings: BookshelfSettings, dark: Boolean, accent: Int?, view: BookshelfView) =
        "${settings.layout}|${settings.coverSize}|${settings.showSetBar}|${settings.setBarSize}|$dark|$accent|${WidgetPaperInk.signature}|$view"

    @Composable
    override fun Content(ui: BookshelfUi, settings: BookshelfSettings, dark: Boolean, onTap: (WidgetTap) -> Action) {
        BookshelfWidgetContent(
            shelf = ui,
            layout = settings.shownLayout,
            showSetBar = settings.showSetBar,
            setBarSize = settings.setBarSize,
            dark = dark,
            onTap = onTap,
            onSet = { set -> actionRunCallback<BookshelfSetAction>(actionParametersOf(TARGET_SET_KEY to set)) },
        )
    }
}
