package io.github.woxakv.koreaderlauncher.app.widget

import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.Preferences
import androidx.glance.action.Action
import io.github.woxakv.koreaderlauncher.domain.library.GetNextInSeriesUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryMessage
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesSettings
import io.github.woxakv.koreaderlauncher.domain.library.NextInSeriesView
import io.github.woxakv.koreaderlauncher.domain.library.WidgetTap
import io.github.woxakv.koreaderlauncher.presentation.widget.CoverSize
import io.github.woxakv.koreaderlauncher.presentation.widget.nextInSeriesTagScale
import androidx.compose.ui.unit.DpSize
import io.github.woxakv.koreaderlauncher.presentation.widget.NextInSeriesUi
import io.github.woxakv.koreaderlauncher.presentation.widget.NextInSeriesWidgetContent
import io.github.woxakv.koreaderlauncher.presentation.widget.toUi

class NextInSeriesGlanceWidget(
    private val getNextInSeries: GetNextInSeriesUseCase,
) : LibraryGlanceWidget<NextInSeriesSettings, NextInSeriesView, NextInSeriesUi>() {

    override val kind = ReadingWidgetKind.NEXT_IN_SERIES

    override val settingsActivity = NextInSeriesConfigureActivity::class.java

    override fun settingsFrom(state: Preferences) = state.toNextInSeriesSettings()

    override fun views(settings: NextInSeriesSettings, appWidgetId: Int) = getNextInSeries(settings)

    override fun emptyView(message: LibraryMessage) = NextInSeriesView.Empty(message)

    override fun tagScale(settings: NextInSeriesSettings, size: DpSize, textScale: Float, fontScale: Float) =
        nextInSeriesTagScale(settings, size, textScale, fontScale)

    override fun coverCount(settings: NextInSeriesSettings) = 1

    override fun toUi(resources: Resources, view: NextInSeriesView, size: CoverSize, dark: Boolean, accent: Int?) = view.toUi(resources, size, dark, accent)

    override fun signature(settings: NextInSeriesSettings, dark: Boolean, accent: Int?, view: NextInSeriesView) =
        "${settings.showCover}|$dark|$accent|${WidgetPaperInk.signature}|$view"

    @Composable
    override fun Content(
        ui: NextInSeriesUi,
        settings: NextInSeriesSettings,
        dark: Boolean,
        onTap: (WidgetTap) -> Action,
    ) {
        NextInSeriesWidgetContent(ui = ui, dark = dark, onTap = onTap, showCover = settings.showCover)
    }
}
