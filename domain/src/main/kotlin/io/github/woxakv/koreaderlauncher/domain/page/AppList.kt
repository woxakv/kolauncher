package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp

/**
 * One entry of an App List. [app] null means the slot is empty and shows a placeholder.
 * [customLabel], when set, is shown instead of the app's label; the app's label itself is looked up
 * when the list is drawn, so a rename in the drawer shows here too.
 */
data class AppSlot(
    val app: AppId? = null,
    val customLabel: String? = null,
)

/** How many empty slots a new App List starts with. */
const val DEFAULT_APP_LIST_SLOT_COUNT = 4

/** The range an App List's slot count may be set to. */
const val MIN_APP_LIST_SLOT_COUNT = 1
const val MAX_APP_LIST_SLOT_COUNT = 8

/**
 * This list with exactly [desiredCount] slots, clamped to [MIN_APP_LIST_SLOT_COUNT]..
 * [MAX_APP_LIST_SLOT_COUNT]. Growing appends empty slots; shrinking drops trailing slots, filled or
 * not. Returns this same instance when the count is already right.
 */
fun LauncherWidget.AppList.resizeAppSlots(desiredCount: Int): LauncherWidget.AppList {
    val target = desiredCount.coerceIn(MIN_APP_LIST_SLOT_COUNT, MAX_APP_LIST_SLOT_COUNT)
    return when {
        slots.size == target -> this
        slots.size > target -> copy(slots = slots.take(target))
        else -> copy(slots = slots + List(target - slots.size) { AppSlot() })
    }
}

/** Puts [app] in slot [index], dropping any custom label the slot had for its previous app. */
fun LauncherWidget.AppList.withApp(index: Int, app: AppId?): LauncherWidget.AppList =
    updateSlot(index) { AppSlot(app = app) }

/** Renames slot [index]; a blank [label] goes back to the app's own label. */
fun LauncherWidget.AppList.withCustomLabel(index: Int, label: String?): LauncherWidget.AppList =
    updateSlot(index) { it.copy(customLabel = label?.trim()?.ifEmpty { null }) }

private fun LauncherWidget.AppList.updateSlot(index: Int, transform: (AppSlot) -> AppSlot) =
    if (index !in slots.indices) this
    else copy(slots = slots.mapIndexed { i, slot -> if (i == index) transform(slot) else slot })

/*
 * Default footprint of an App List. One cell per slot along the list's direction; the other axis
 * comes from the grid, capped at MAX_DEFAULT_SPAN_X so a list doesn't stretch across a tablet.
 * Only the default: the user may resize freely afterwards, which never changes the slot count.
 */

/** Width of a vertical list: from the grid. */
fun defaultAppListSpanX(columnCount: Int): Int = columnCount.coerceIn(1, MAX_DEFAULT_SPAN_X)

/** Height of a vertical list: one row per slot. */
fun defaultAppListSpanY(slotCount: Int): Int = slotCount.coerceAtLeast(1)

/** Width of a horizontal list: one column per slot. */
fun defaultAppListSpanXForSlots(slotCount: Int): Int = slotCount.coerceAtLeast(1)

/** Height of a horizontal list: from the grid. */
fun defaultAppListSpanYForGrid(rowCount: Int): Int = rowCount.coerceIn(1, MAX_DEFAULT_SPAN_X)

/** What one App List slot shows, once its app has been looked up among the installed apps. */
sealed interface AppListEntry {
    /** No app chosen yet. */
    data object Empty : AppListEntry

    /** An installed app, with the label to show. */
    data class App(val app: AppId, val label: String) : AppListEntry

    /** The slot's app is no longer installed (or its profile is gone). */
    data class Unavailable(val app: AppId, val label: String) : AppListEntry
}

/** The label an entry shows, or null for an empty slot. */
val AppListEntry.label: String?
    get() = when (this) {
        AppListEntry.Empty -> null
        is AppListEntry.App -> label
        is AppListEntry.Unavailable -> label
    }

/**
 * Each slot as it should be shown, given [installed]: every installed app, hidden ones included,
 * with the user's drawer renames applied (as AppCatalog lists them). A slot's custom label wins
 * over the app's label.
 */
fun LauncherWidget.AppList.entries(installed: List<InstalledApp>): List<AppListEntry> {
    val byId = installed.associateBy { it.id }
    return slots.map { slot ->
        val app = slot.app ?: return@map AppListEntry.Empty
        val found = byId[app]
        if (found != null) {
            AppListEntry.App(app, slot.customLabel ?: found.label)
        } else {
            AppListEntry.Unavailable(app, slot.customLabel ?: app.packageName)
        }
    }
}
