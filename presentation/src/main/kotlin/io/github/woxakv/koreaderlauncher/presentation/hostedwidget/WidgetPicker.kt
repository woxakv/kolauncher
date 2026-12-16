package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFullScreenDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.page.StackingAction
import io.github.woxakv.koreaderlauncher.presentation.drawer.DrawerTabs
import io.github.woxakv.koreaderlauncher.presentation.drawer.ProfileBadge
import io.github.woxakv.koreaderlauncher.presentation.page.ItemCardSection
import io.github.woxakv.koreaderlauncher.presentation.page.LauncherWidgetKind
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetGroup
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo

/**
 * Everything between "Add widget" and a widget on the Page: the picker, the system bind-permission
 * screen, and the widget's configuration screen. Finished widgets go to [onPlace].
 */
@Composable
fun HostedWidgetFlow(
    viewModel: WidgetPickerViewModel,
    onPlace: (WidgetPlacement) -> Unit,
    launcherKinds: List<LauncherWidgetKind> = emptyList(),
    onPickLauncher: (LauncherWidgetKind) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val host = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, LauncherWidgetHostEntryPoint::class.java)
            .launcherWidgetHost()
    }
    val place by rememberUpdatedState(onPlace)

    LaunchedEffect(viewModel) { viewModel.placements.collect { place(it) } }
    LaunchedEffect(host, viewModel) { host.configured.collect(viewModel::onConfigureResult) }

    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onBindResult()
    }

    LaunchedEffect(state.request) {
        when (val request = state.request) {
            null -> Unit
            is WidgetHostRequest.AskBindPermission -> {
                viewModel.onRequestLaunched()
                try {
                    bindLauncher.launch(host.bindPermissionIntent(request.appWidgetId, request.provider))
                } catch (_: ActivityNotFoundException) {
                    viewModel.onBindResult()
                }
            }
            is WidgetHostRequest.Configure -> {
                viewModel.onRequestLaunched()
                val activity = context.findActivity()
                if (activity == null || !host.startConfigure(activity, request.appWidgetId)) {
                    viewModel.onConfigureResult(configured = false)
                }
            }
        }
    }

    if (state.visible) {
        val names = launcherKinds.associateWith { stringResource(it.label) }
        WidgetPickerDialog(
            query = state.query,
            groups = state.groups,
            tabs = state.tabs,
            selectedTab = state.selectedTab,
            searchesAllProfiles = state.searchesAllProfiles,
            onTabSelected = viewModel::onTabSelected,
            onQueryChange = viewModel::onQueryChange,
            onPick = viewModel::onWidgetChosen,
            launcherKinds = launcherKinds.matching(state.query) { names.getValue(it) },
            onPickLauncher = { kind ->
                viewModel.onDismiss()
                onPickLauncher(kind)
            },
            onDismiss = viewModel::onDismiss,
            preview = { widget -> WidgetPreviewImage(host, widget.provider, Modifier.padding(top = KoSpacing.S)) },
        )
    }
}

/** The Launcher widgets whose name contains [query], ignoring case; all of them for a blank query. */
internal fun List<LauncherWidgetKind>.matching(query: String, name: (LauncherWidgetKind) -> String): List<LauncherWidgetKind> =
    filter { name(it).contains(query.trim(), ignoreCase = true) }

/** Full-screen list of widgets: the Launcher widgets first, then the Hosted ones grouped by app. */
@Composable
private fun WidgetPickerDialog(
    query: String,
    groups: List<WidgetGroup>,
    tabs: List<ProfileType>,
    selectedTab: ProfileType,
    searchesAllProfiles: Boolean,
    onTabSelected: (ProfileType) -> Unit,
    onQueryChange: (String) -> Unit,
    onPick: (WidgetProviderInfo) -> Unit,
    launcherKinds: List<LauncherWidgetKind>,
    onPickLauncher: (LauncherWidgetKind) -> Unit,
    onDismiss: () -> Unit,
    preview: @Composable (WidgetProviderInfo) -> Unit,
) {
    KoFullScreenDialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
                ) {
                    Text(stringResource(R.string.add_widget), style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
                    KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text)
                }
                KoTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(R.string.search_widgets),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M),
                )
                if (tabs.isNotEmpty() && !searchesAllProfiles) DrawerTabs(tabs, selectedTab, onTabSelected)
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // KoLauncher's own widgets belong with the personal ones; a search lists them whatever the tab.
                    if (launcherKinds.isNotEmpty() && (tabs.isEmpty() || searchesAllProfiles || selectedTab == ProfileType.PERSONAL)) {
                        item(key = "app:launcher") {
                            Text(
                                stringResource(R.string.kolauncher_widgets),
                                style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader),
                                modifier = Modifier.padding(start = KoSpacing.M, end = KoSpacing.M, top = KoSpacing.M, bottom = KoSpacing.XS),
                            )
                            KoDivider()
                        }
                        items(launcherKinds, key = { "launcher:${it.name}" }) { kind ->
                            Text(
                                stringResource(kind.label),
                                style = MaterialTheme.typography.styleFor(KoTextRole.Body),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = KoSpacing.XL + KoSpacing.M)
                                    .clickable { onPickLauncher(kind) }
                                    .padding(horizontal = KoSpacing.L, vertical = KoSpacing.S),
                            )
                        }
                    }
                    groups.forEach { group ->
                        // Lazy keys must be Bundle-storable: strings only.
                        item(key = "app:${group.key}") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = KoSpacing.M, end = KoSpacing.M, top = KoSpacing.M, bottom = KoSpacing.XS),
                            ) {
                                Text(group.appLabel, style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
                                // Tabs say which profile it is; when they are not shown (a search, or no tabs) the mark does.
                                if (tabs.isEmpty() || searchesAllProfiles) ProfileBadge(group.profile)
                            }
                            KoDivider()
                        }
                        items(group.widgets, key = { "widget:${group.key}/${it.provider.className}" }) { widget ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = KoSpacing.XL + KoSpacing.M)
                                    .clickable { onPick(widget) }
                                    .padding(horizontal = KoSpacing.L, vertical = KoSpacing.S),
                            ) {
                                Text(widget.label, style = MaterialTheme.typography.styleFor(KoTextRole.Body))
                                Text(
                                    "${widget.minWidthDp} × ${widget.minHeightDp} dp",
                                    style = MaterialTheme.typography.styleFor(KoTextRole.Caption),
                                )
                                preview(widget)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A Hosted widget's options: its own configuration screen if [onConfigure] is given, and where it
 * sits in a stack of overlapping items.
 */
@Composable
fun HostedWidgetOptionsDialog(
    label: String,
    overlapsOthers: Boolean,
    onRestack: (StackingAction) -> Unit,
    onDismiss: () -> Unit,
    onConfigure: (() -> Unit)? = null,
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            Column {
                if (onConfigure != null) {
                    KoButton(
                        onClick = {
                            onDismiss()
                            onConfigure()
                        },
                        label = stringResource(R.string.configure),
                        variant = KoButtonVariant.Secondary,
                    )
                }
                ItemCardSection()
                if (overlapsOthers) {
                    Text(stringResource(R.string.stacking), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
                    StackingAction.entries.forEach { action ->
                        KoButton(onClick = { onRestack(action) }, label = action.label, variant = KoButtonVariant.Text)
                    }
                } else {
                    Text(stringResource(R.string.move_resize_hint))
                }
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.ok), variant = KoButtonVariant.Primary) },
    )
}

private val StackingAction.label: String
    @Composable get() = when (this) {
        StackingAction.BRING_TO_FRONT -> stringResource(R.string.bring_to_front)
        StackingAction.BRING_FORWARD -> stringResource(R.string.bring_forward)
        StackingAction.SEND_BACKWARD -> stringResource(R.string.send_backward)
        StackingAction.SEND_TO_BACK -> stringResource(R.string.send_to_back)
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
