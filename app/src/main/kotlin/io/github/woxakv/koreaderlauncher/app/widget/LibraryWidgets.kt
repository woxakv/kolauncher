package io.github.woxakv.koreaderlauncher.app.widget

import javax.inject.Inject

/** One kind of widget that shows the Library, and so needs it scanned while one is placed. */
interface LibraryWidget {
    suspend fun isPlaced(): Boolean

    /** Redraws each placed one whose content is no longer what it last drew. */
    suspend fun redrawChanged()
}

/** Every kind of widget that shows the Library. A new kind is added to the injected constructor. */
class LibraryWidgets(private val kinds: List<LibraryWidget>) {

    @Inject
    constructor(bookshelf: BookshelfLibraryWidget, nextInSeries: NextInSeriesLibraryWidget) :
        this(listOf(bookshelf, nextInSeries))

    /** Whether the Library is worth scanning at all. */
    suspend fun anyPlaced(): Boolean = kinds.any { it.isPlaced() }

    suspend fun redrawChanged() = kinds.forEach { it.redrawChanged() }
}
