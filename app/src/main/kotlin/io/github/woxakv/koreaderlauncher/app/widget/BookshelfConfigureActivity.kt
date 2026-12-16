package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.presentation.bookshelf.BookshelfSettingsScreen
import javax.inject.Inject

/** A Bookshelf widget's settings screen. */
@AndroidEntryPoint
class BookshelfConfigureActivity : LibraryWidgetConfigureActivity<BookshelfSettings>() {
    override val kind = ReadingWidgetKind.BOOKSHELF

    @Inject
    lateinit var getBookshelf: GetBookshelfUseCase

    override fun read(state: Preferences) = state.toBookshelfSettings()

    override fun write(state: MutablePreferences, settings: BookshelfSettings) = state.putBookshelfSettings(settings)

    override suspend fun redraw(glanceId: GlanceId) = BookshelfGlanceWidget(getBookshelf).update(this, glanceId)

    @Composable
    override fun SettingsScreen(
        settings: BookshelfSettings,
        names: LibraryNames,
        onChange: (BookshelfSettings) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    ) = BookshelfSettingsScreen(settings, names, onChange, onSave, onCancel, onRescan)
}
