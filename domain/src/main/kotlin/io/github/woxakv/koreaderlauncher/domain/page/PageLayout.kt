package io.github.woxakv.koreaderlauncher.domain.page

import kotlinx.coroutines.flow.Flow

/**
 * Every Page, in order, and the [grid] they were last laid out on (null until a grid has been
 * measured). Showing the layout on a different grid goes through [Page.rescaleForGrid], so a rotation
 * or cell-size change never rewrites what is stored until the user edits.
 *
 * [currentPageId] is the Page the home screen shows, kept by id so reordering or removing other
 * Pages never changes it; see [currentPage]. Adding, removing, renaming and reordering Pages are in
 * PageList.kt.
 */
data class PageLayout(
    val pages: List<Page>,
    val grid: GridSpec? = null,
    val currentPageId: String? = null,
) {
    /** The Page the home screen shows: [currentPageId], or the first Page if that is unset or gone. */
    val currentPage: Page get() = pages.firstOrNull { it.id == currentPageId } ?: pages.first()

    /** The Page with [pageId] as shown on [grid]. */
    fun page(pageId: String, grid: GridSpec?): Page? {
        val page = pages.firstOrNull { it.id == pageId } ?: return null
        val from = this.grid
        return if (from == null || grid == null) page else page.rescaleForGrid(from, grid)
    }

    companion object {
        const val FIRST_PAGE_ID = "home"

        /** What a fresh install shows: one Page with a Clock at the top and an App List under it. */
        fun firstLaunch(homeName: String = PageNames.English.home()) = PageLayout(
            pages = listOf(
                Page(
                    id = FIRST_PAGE_ID,
                    name = homeName,
                    items = listOf(
                        PageItem(
                            id = "first-clock",
                            col = 0,
                            row = 0,
                            spanX = FIRST_SPAN_X,
                            spanY = DEFAULT_CLOCK_SPAN_Y,
                            widget = LauncherWidget.Clock(),
                        ),
                        PageItem(
                            id = "first-app-list",
                            col = 0,
                            row = DEFAULT_CLOCK_SPAN_Y,
                            spanX = FIRST_SPAN_X,
                            spanY = defaultAppListSpanY(DEFAULT_APP_LIST_SLOT_COUNT),
                            widget = LauncherWidget.AppList(),
                        ),
                    ),
                ),
            ),
        )

        /** Narrow enough for a phone-width grid, which hasn't been measured yet on first launch. */
        private const val FIRST_SPAN_X = 6

        /** One empty Page: what is left when a stored layout can't be read. */
        fun initial(homeName: String = PageNames.English.home()) =
            PageLayout(pages = listOf(Page(id = FIRST_PAGE_ID, name = homeName)))
    }
}

/** Where the [PageLayout] is kept. */
interface PageLayoutRepository {
    val layout: Flow<PageLayout>

    /** Replaces the stored layout with [transform] applied to it, atomically. */
    suspend fun update(transform: (PageLayout) -> PageLayout)
}

/** Makes the stable id a new [PageItem] keeps for its lifetime. */
fun interface ItemIdGenerator {
    fun newId(): String
}
