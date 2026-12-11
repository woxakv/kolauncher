package io.github.woxakv.koreaderlauncher.app.widget

import androidx.glance.appwidget.GlanceAppWidget
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import javax.inject.Inject

@AndroidEntryPoint
class BookshelfWidgetReceiver : LibraryWidgetReceiver() {

    @Inject
    lateinit var getBookshelf: GetBookshelfUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = BookshelfGlanceWidget(getBookshelf)
}
