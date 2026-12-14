package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import javax.inject.Inject

/** The placed Bookshelf widgets. */
class BookshelfLibraryWidget @Inject constructor(
    @ApplicationContext context: Context,
    getBookshelf: GetBookshelfUseCase,
) : PlacedLibraryWidget(context, BookshelfWidgetReceiver::class.java, { BookshelfGlanceWidget(getBookshelf) })
