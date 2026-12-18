package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoCardFill
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.domain.apps.labelOf
import io.github.woxakv.koreaderlauncher.domain.page.AppListEntry
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.page.overlaps
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.HostedWidgetOptionsDialog
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.HostedWidgetView

/*
 * Every widget type on a Page, in one place: how it is drawn, what a tap on it does, and its
 * options dialog. A new widget type adds a branch to each `when` below (the compiler insists),
 * plus its own content and options composables in a file of its own.
 */

/** What a widget on the Page can read and do, wired by PageScreen. Item ids address the target. */
internal class PageItemActions(
    /** Every installed app, hidden ones included, with renamed labels. */
    val installed: List<InstalledApp>,
    val launchEntry: (AppListEntry) -> Unit,
    /** False when no app is chosen, so the caller opens the system's own screen. */
    val openChosenApp: (itemId: String) -> Boolean,
    val select: (itemId: String) -> Unit,
    val update: (itemId: String, transform: (LauncherWidget) -> LauncherWidget) -> Unit,
    val restack: (itemId: String, StackingAction) -> Unit,
    val setCard: (itemId: String, card: Boolean) -> Unit,
    val setSpacing: (itemId: String, spacing: WidgetSpacing) -> Unit,
    /** Picks the item up to place it on another Page. */
    val carry: (itemId: String) -> Unit,
    /** Opens a Hosted widget's configuration screen; null if it has none. */
    val configureAction: (appWidgetId: Int) -> (() -> Unit)?,
    val appPicker: AppPickerViewModel,
) {
    fun labelOf(app: AppId): String = installed.labelOf(app)
}

/** [PageItemActions.update] for one widget type: any other widget is left alone. */
internal inline fun <reified T : LauncherWidget> PageItemActions.update(itemId: String, crossinline transform: (T) -> T) =
    update(itemId) { widget -> if (widget is T) transform(widget) else widget }

/** The widget [item] shows, [heightPx] tall. [editing] is true while any item is being edited. */
@Composable
internal fun PageItemContent(item: PageItem, heightPx: Int, editing: Boolean, actions: PageItemActions) {
    CardFrame(item.card) {
        when (val widget = item.widget) {
            is LauncherWidget.Clock -> ClockWidget(widget, heightPx)
            is LauncherWidget.AppList -> AppListItem(item.id, widget, editing, actions)
            is HostedWidget -> HostedWidgetView(
                widget = widget,
                interactive = !editing,
                onLongPress = { actions.select(item.id) },
                // This app's own widgets draw their spacing themselves; another app's is padded from outside.
                padding = if (widget.provider.packageName == LocalContext.current.packageName) {
                    PaddingValues()
                } else {
                    LocalContentSpacing.current.externalPadding()
                },
            )
        }
    }
}

/**
 * Draws [content] on a card when [card] is on: the outline and corners of the design tokens, and the
 * Card fill if the user set one; with none the card stays transparent.
 */
@Composable
private fun CardFrame(card: Boolean, content: @Composable () -> Unit) {
    if (!card) return content()
    val shape = MaterialTheme.shapes.medium
    val fill = LocalKoCardFill.current
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill, shape) else Modifier)
            .koBorder(MaterialTheme.colorScheme.outline, shape),
    ) { content() }
}

/**
 * A tap on [item] while nothing is being edited. App List entries and Hosted widgets take their own
 * taps, so only the whole-widget taps are handled here.
 */
internal fun PageItemActions.onItemTap(item: PageItem, context: Context) {
    when (item.widget) {
        is LauncherWidget.Clock ->
            if (!openChosenApp(item.id)) openSystemAlarms(context)
        is LauncherWidget.AppList, is HostedWidget -> Unit
    }
}

/** The options dialog for [item] on [page], with whatever pickers it opens. */
@Composable
internal fun PageItemOptions(
    item: PageItem,
    page: Page,
    globalSpacing: PageSpacing,
    canMove: Boolean,
    actions: PageItemActions,
    onDismiss: () -> Unit,
) {
    val overlapsOthers = page.items.any { it.id != item.id && it.overlaps(item) }
    val onRestack: (StackingAction) -> Unit = { actions.restack(item.id, it) }
    // Keyed so one item's open picker never carries over to the next item's options.
    key(item.id) {
      CompositionLocalProvider(LocalItemCard provides ItemCardControl(
          card = item.card,
          onCarry = if (canMove) ({ actions.carry(item.id); onDismiss() }) else null,
          onChange = { actions.setCard(item.id, it) },
      )) {
       CompositionLocalProvider(LocalItemSpacing provides ItemSpacingControl(
           global = globalSpacing,
           own = item.spacing,
           onChange = { actions.setSpacing(item.id, it) },
       )) {
        when (val widget = item.widget) {
            is LauncherWidget.Clock -> ClockOptions(item.id, widget, overlapsOthers, actions, onRestack, onDismiss)
            is LauncherWidget.AppList -> AppListOptions(item.id, widget, overlapsOthers, actions, onRestack, onDismiss)
            is HostedWidget -> HostedWidgetOptionsDialog(
                label = stringResource(R.string.widget),
                overlapsOthers = overlapsOthers,
                onRestack = onRestack,
                onDismiss = onDismiss,
                onConfigure = actions.configureAction(widget.appWidgetId),
            )
        }
       }
      }
    }
}
