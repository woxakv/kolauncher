package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost

/** Frees Hosted widget ids that no Page holds any more, so the system can reclaim them. */
fun interface HostedWidgetIdReleaser {
    suspend fun release(appWidgetIds: List<Int>)
}

/*
 * One use case per change to the list of Pages (as opposed to what is on one, see
 * PageItemUseCases.kt). The pure operations they store are in PageList.kt.
 */

/** Adds an empty Page at the end, named after its position. */
class AddPageUseCase(
    private val repository: PageLayoutRepository,
    private val ids: ItemIdGenerator,
    private val names: PageNames = PageNames.English,
) {
    /** Returns the new Page's id. */
    suspend operator fun invoke(): String {
        val id = ids.newId()
        repository.update { layout -> layout.addPage(id, name = names.page(layout.pages.size + 1)) }
        return id
    }
}

/**
 * Removes a Page with all its widgets, then frees the Hosted widget ids it held, the same way as
 * when one item goes (see RemoveItemUseCase).
 */
class RemovePageUseCase(
    private val repository: PageLayoutRepository,
    private val hostedWidgetIds: HostedWidgetIdReleaser,
) {
    /** False when [pageId] can't be removed (the only Page, or not found). */
    suspend operator fun invoke(pageId: String): Boolean {
        var removal: PageRemoval? = null
        repository.update { layout ->
            removal = layout.removePage(pageId)
            removal?.layout ?: layout
        }
        val removed = removal?.removed ?: return false
        hostedWidgetIds.releaseHeldBy(removed.items.map { it.widget })
        return true
    }
}

class RenamePageUseCase(private val repository: PageLayoutRepository) {
    /** A blank [name] is refused. */
    suspend operator fun invoke(pageId: String, name: String) = repository.update { it.renamePage(pageId, name) }
}

class MovePageUseCase(private val repository: PageLayoutRepository) {
    /** Moves [pageId] to [toIndex], clamped to the list. */
    suspend operator fun invoke(pageId: String, toIndex: Int) = repository.update { it.movePage(pageId, toIndex) }
}

/** A swipe from the current Page: turns to the next or previous one and remembers it. */
class TurnPageUseCase(private val repository: PageLayoutRepository) {
    /**
     * Returns where the turn led. At either end nothing changes and the caller gets
     * [PageTurn.PastFirst] or [PageTurn.PastLast].
     */
    suspend operator fun invoke(step: PageStep): PageTurn {
        var turn: PageTurn = PageTurn.PastLast
        repository.update { layout ->
            turn = layout.turnPage(step)
            (turn as? PageTurn.ToPage)?.let { layout.withCurrentPage(it.pageId) } ?: layout
        }
        return turn
    }
}

/** A ready-made set of widgets the user adds as a new Page. */
enum class PagePreset {
    /** A Clock over an App List: nothing else, for a quiet home screen. */
    MINIMAL,

    /** Currently Reading, Reading Stats and a Bookshelf, which are Reading widgets of this app. */
    READING_DASHBOARD,
}

/** The new Page and how many of the preset's widgets could not be placed. */
data class PresetResult(val pageId: String, val skipped: Int)

/**
 * Adds a new Page holding [PagePreset]'s widgets. An existing Page is never changed. A widget that finds no
 * room, or that Android would not bind without asking, is left out and counted in [PresetResult.skipped];
 * the Page is still added.
 */
class AddPagePresetUseCase(
    private val repository: PageLayoutRepository,
    private val ids: ItemIdGenerator,
    private val addLauncherWidget: AddLauncherWidgetUseCase,
    private val widgetHost: WidgetHost = WidgetHost.None,
    private val addHostedWidget: AddHostedWidgetUseCase? = null,
    /** This app's package, whose Reading widgets the dashboard is made of. */
    private val ownPackage: String = "",
    private val names: PageNames = PageNames.English,
) {
    suspend operator fun invoke(preset: PagePreset): PresetResult {
        val pageId = ids.newId()
        repository.update { layout -> layout.addPage(pageId, name = names.preset(preset)) }
        val target = PageTarget(pageId, grid = null)
        var skipped = 0
        when (preset) {
            PagePreset.MINIMAL -> {
                addLauncherWidget(target, LauncherWidget.Clock(showDate = true))
                addLauncherWidget(target, LauncherWidget.AppList())
            }
            PagePreset.READING_DASHBOARD -> DASHBOARD_RECEIVERS.forEach { receiver ->
                if (!placeOwnWidget(target, receiver)) skipped++
            }
        }
        return PresetResult(pageId, skipped)
    }

    /** Binds and places this app's widget [receiver] without asking the user; false if that wasn't possible. */
    private suspend fun placeOwnWidget(target: PageTarget, receiver: String): Boolean {
        val adder = addHostedWidget ?: return false
        val info = widgetHost.installedProviders()
            .firstOrNull { it.provider.packageName == ownPackage && it.provider.className.endsWith(receiver) }
            ?: return false
        val appWidgetId = widgetHost.allocateId()
        if (!widgetHost.bindIfAllowed(appWidgetId, info.provider)) {
            widgetHost.deleteId(appWidgetId)
            return false
        }
        // The adder frees the id itself when the Page has no room.
        return adder(target, HostedWidget(appWidgetId, info.provider), info.minWidthDp, info.minHeightDp) != null
    }

    private companion object {
        val DASHBOARD_RECEIVERS = listOf("CurrentlyReadingWidgetReceiver", "StatsWidgetReceiver", "BookshelfWidgetReceiver")
    }
}
