package io.github.woxakv.koreaderlauncher.app.widget

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.R
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.domain.highlights.GetHighlightOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetDailyReadingStatsUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreaderlauncher.domain.wordoftheday.GetWordOfTheDayUseCase
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryWidgetSettingsScreen
import javax.inject.Inject

/** The settings of a widget that has none of its own. */
object NoSettings

/** A settings screen holding only Advanced Appearance, for a widget with nothing else to set. */
abstract class TextOnlyConfigureActivity(@StringRes private val title: Int) : LibraryWidgetConfigureActivity<NoSettings>() {
    override val scansLibrary = false

    override fun read(state: Preferences) = NoSettings

    override fun write(state: MutablePreferences, settings: NoSettings) = Unit

    @Composable
    override fun SettingsScreen(
        settings: NoSettings,
        names: LibraryNames,
        onChange: (NoSettings) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    ) = LibraryWidgetSettingsScreen(stringResource(title), onSave, onCancel, onRescan = null) {}
}

@AndroidEntryPoint
class StatsConfigureActivity : TextOnlyConfigureActivity(R.string.config_title_stats) {
    @Inject
    lateinit var getReadingStatsSummary: GetReadingStatsSummaryUseCase

    @Inject
    lateinit var getDailyReadingStats: GetDailyReadingStatsUseCase

    override val kind = ReadingWidgetKind.READING_STATS

    override suspend fun redraw(glanceId: GlanceId) =
        StatsGlanceWidget(getReadingStatsSummary, getDailyReadingStats).update(this, glanceId)
}

@AndroidEntryPoint
class HighlightOfTheDayConfigureActivity : TextOnlyConfigureActivity(R.string.config_title_highlight) {
    @Inject
    lateinit var getHighlightOfTheDay: GetHighlightOfTheDayUseCase

    override val kind = ReadingWidgetKind.HIGHLIGHT_OF_THE_DAY

    override suspend fun redraw(glanceId: GlanceId) =
        HighlightOfTheDayGlanceWidget(getHighlightOfTheDay).update(this, glanceId)
}

@AndroidEntryPoint
class WordOfTheDayConfigureActivity : TextOnlyConfigureActivity(R.string.config_title_word) {
    @Inject
    lateinit var getWordOfTheDay: GetWordOfTheDayUseCase

    override val kind = ReadingWidgetKind.WORD_OF_THE_DAY

    override suspend fun redraw(glanceId: GlanceId) =
        WordOfTheDayGlanceWidget(getWordOfTheDay).update(this, glanceId)
}

@AndroidEntryPoint
class CurrentCoverConfigureActivity : TextOnlyConfigureActivity(R.string.config_title_cover) {
    @Inject
    lateinit var getCurrentBook: GetCurrentBookUseCase

    override val kind = ReadingWidgetKind.CURRENT_COVER

    override suspend fun redraw(glanceId: GlanceId) =
        CurrentCoverGlanceWidget(getCurrentBook).update(this, glanceId)
}
