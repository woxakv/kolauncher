package io.github.woxakv.koreaderlauncher.domain.page

/*
 * Adding, removing, renaming and reordering Pages, and choosing the current one. All pure: each
 * returns a new PageLayout and leaves the receiver untouched. An id that matches no Page is a no-op.
 */

/** Makes [pageId] the current Page. Does nothing if no Page has that id. */
fun PageLayout.withCurrentPage(pageId: String): PageLayout =
    if (pages.any { it.id == pageId }) copy(currentPageId = pageId) else this

/** Adds an empty Page called [name] after the last one. */
fun PageLayout.addPage(id: String, name: String): PageLayout =
    copy(pages = pages + Page(id = id, name = name))

/** Moves [pageId] to [toIndex] (clamped to the list), keeping the order of the others. */
fun PageLayout.movePage(pageId: String, toIndex: Int): PageLayout {
    val page = pages.firstOrNull { it.id == pageId } ?: return this
    val rest = pages - page
    val index = toIndex.coerceIn(0, rest.size)
    return copy(pages = rest.take(index) + page + rest.drop(index))
}

/** Renames [pageId] to [name], trimmed. A blank name is refused (no change). */
fun PageLayout.renamePage(pageId: String, name: String): PageLayout {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return this
    return copy(pages = pages.map { if (it.id == pageId) it.copy(name = trimmed) else it })
}

/**
 * The result of removing a Page: the new [layout], and the [removed] Page, whose Hosted widget ids
 * the caller must free once [layout] is stored.
 */
data class PageRemoval(val layout: PageLayout, val removed: Page) {
    val freedHostedWidgetIds: List<Int> get() = removed.hostedWidgetIds()
}

/**
 * Removes [pageId] and everything on it. Null when there is no such Page or it is the only one
 * (the home screen always has a Page). If it was the current Page, the one before it becomes
 * current (or the one after, if it was first).
 */
fun PageLayout.removePage(pageId: String): PageRemoval? {
    val index = pages.indexOfFirst { it.id == pageId }
    if (index < 0 || pages.size < 2) return null
    val removed = pages[index]
    val remaining = pages - removed
    val current = if (currentPage.id == pageId) remaining[(index - 1).coerceAtLeast(0)].id else currentPageId
    return PageRemoval(
        layout = copy(pages = remaining, currentPageId = current),
        removed = removed,
    )
}

/** Every Hosted widget id held by the widgets on this Page. */
fun Page.hostedWidgetIds(): List<Int> = items.flatMap { it.widget.hostedWidgetIds() }

/**
 * The Hosted widget ids a widget holds and that must be freed when it goes away with its Page.
 * Each new [PageWidget] type must say what it holds here.
 */
fun PageWidget.hostedWidgetIds(): List<Int> = when (this) {
    is LauncherWidget -> emptyList()
    is HostedWidget -> listOf(appWidgetId)
}

/** Which way a horizontal swipe turns the Pages. */
enum class PageStep { PREVIOUS, NEXT }

/** Where a swipe from the current Page leads. */
sealed interface PageTurn {
    /** Show [pageId]. */
    data class ToPage(val pageId: String) : PageTurn

    /** A swipe back from the first Page: there is no Page there, so an edge action may run. */
    data object PastFirst : PageTurn

    /** A swipe on from the last Page: there is no Page there, so an edge action may run. */
    data object PastLast : PageTurn
}

/** Where a [step] from the current Page leads. Doesn't change the layout; see [withCurrentPage]. */
fun PageLayout.turnPage(step: PageStep): PageTurn {
    val index = pages.indexOf(currentPage)
    val target = if (step == PageStep.NEXT) index + 1 else index - 1
    return when {
        target < 0 -> PageTurn.PastFirst
        target > pages.lastIndex -> PageTurn.PastLast
        else -> PageTurn.ToPage(pages[target].id)
    }
}
