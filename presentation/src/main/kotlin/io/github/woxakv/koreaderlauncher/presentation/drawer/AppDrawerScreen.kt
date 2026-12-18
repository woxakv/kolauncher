package io.github.woxakv.koreaderlauncher.presentation.drawer

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalCustomFonts
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalDrawerText
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenu
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTabs
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.apps.InstalledApp
import io.github.woxakv.koreaderlauncher.presentation.apps.AppIcon
import io.github.woxakv.koreaderlauncher.presentation.apps.OwnAppIcon
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.shortcuts.PinnedShortcut

/**
 * The app drawer: every visible app plus the Stats and Vocabulary screens,
 * searchable as you type, with work and Private Space apps in their own
 * sections. Long-pressing an app offers App Info, Rename, Hide and, where the
 * system allows it, Uninstall. Pinned shortcuts are listed too; long-pressing one offers Remove.
 */
@Composable
fun AppDrawerScreen(
    query: String,
    state: AppDrawerUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onEntrySelected: (DrawerEntry) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onUninstall: (InstalledApp) -> Unit,
    onHide: (InstalledApp) -> Unit,
    onRename: (InstalledApp, String) -> Unit,
    onTogglePaused: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
    onUnpin: (PinnedShortcut) -> Unit = {},
    onTabSelected: (ProfileType) -> Unit = {},
) {
    var menuFor by remember { mutableStateOf<InstalledApp?>(null) }
    var shortcutMenuFor by remember { mutableStateOf<PinnedShortcut?>(null) }
    var renaming by remember { mutableStateOf<InstalledApp?>(null) }

    Column(modifier = modifier) {
    if (state.tabs.isNotEmpty() && !state.searchesAllProfiles) {
        DrawerTabs(state.tabs, state.selectedTab, onTabSelected)
    }
    SearchableAppList(
        labelStyle = drawerLabelStyle(),
        query = query,
        sections = state.sections.map { AppListSection(key = it.type, items = it.entries) },
        label = { it.label },
        key = { entry ->
            when (entry) {
                is DrawerEntry.App -> entry.app.id
                is DrawerEntry.Shortcut -> entry.shortcut.id.identity
                is DrawerEntry.Screen -> entry.screen
            }
        },
        onQueryChange = onQueryChange,
        onSubmit = onSubmit,
        onItemClick = onEntrySelected,
        onItemLongClick = { entry ->
            when (entry) {
                is DrawerEntry.App -> menuFor = entry.app
                is DrawerEntry.Shortcut -> shortcutMenuFor = entry.shortcut
                is DrawerEntry.Screen -> Unit
            }
        },
        autoFocusSearch = state.autoOpenKeyboard,
        verticalAlignment = state.verticalAlignment,
        arrangement = state.arrangement,
        icon = { entry, size -> DrawerIcon(entry, size) },
        badge = { entry -> if (state.searchesAllProfiles) ProfileBadge(entry.profile) },
        modifier = Modifier.weight(1f),
        sectionHeader = { listSection ->
            state.sections.firstOrNull { it.type == listSection.key }?.let { section ->
                ProfileSectionHeader(section, onTogglePaused)
            }
        },
        rowMenu = { entry ->
            val shortcut = (entry as? DrawerEntry.Shortcut)?.shortcut
            if (shortcut != null) {
                KoMenu(expanded = shortcut == shortcutMenuFor, onDismissRequest = { shortcutMenuFor = null }) {
                    KoMenuItem(
                        text = { Text(stringResource(R.string.remove)) },
                        onClick = {
                            shortcutMenuFor = null
                            onUnpin(shortcut)
                        },
                    )
                }
                return@SearchableAppList
            }
            val app = (entry as? DrawerEntry.App)?.app
            KoMenu(expanded = app != null && app == menuFor, onDismissRequest = { menuFor = null }) {
                if (app == null) return@KoMenu
                KoMenuItem(
                    text = { Text(stringResource(R.string.app_info)) },
                    onClick = {
                        menuFor = null
                        onAppInfo(app)
                    },
                )
                KoMenuItem(
                    text = { Text(stringResource(R.string.rename)) },
                    onClick = {
                        menuFor = null
                        renaming = app
                    },
                )
                KoMenuItem(
                    text = { Text(stringResource(R.string.hide)) },
                    onClick = {
                        menuFor = null
                        onHide(app)
                    },
                )
                if (app.canUninstall) {
                    KoMenuItem(
                        text = { Text(stringResource(R.string.uninstall)) },
                        onClick = {
                            menuFor = null
                            onUninstall(app)
                        },
                    )
                }
            }
        },
    )

    }

    renaming?.let { app ->
        RenameAppDialog(
            app = app,
            onRename = { label ->
                renaming = null
                onRename(app, label)
            },
            onDismiss = { renaming = null },
        )
    }
}

/** The tab row above the search bar: one tab per existing profile. */
@Composable
internal fun DrawerTabs(tabs: List<ProfileType>, selected: ProfileType, onSelect: (ProfileType) -> Unit) {
    // KoTabs draws no background, so the tab row shows the drawer's opacity like the rest.
    KoTabs(
        labels = tabs.map { tab ->
            when (tab) {
                ProfileType.PERSONAL -> stringResource(R.string.profile_personal)
                ProfileType.WORK -> stringResource(R.string.profile_work)
                ProfileType.PRIVATE -> stringResource(R.string.profile_private)
            }
        },
        selectedIndex = tabs.indexOf(selected).coerceAtLeast(0),
        onSelect = { onSelect(tabs[it]) },
    )
}

/**
 * An app's own icon. The launcher's screens show the launcher's icon; pinned shortcuts leave the
 * space blank so every name lines up.
 */
@Composable
private fun DrawerIcon(entry: DrawerEntry, size: Dp) {
    when (entry) {
        is DrawerEntry.App -> AppIcon(entry.app.id, size = size)
        is DrawerEntry.Screen -> OwnAppIcon(size = size)
        is DrawerEntry.Shortcut -> Spacer(Modifier.size(size))
    }
}

/** A small mark after the name of a work or Private Space app in search results; personal apps have none. */
@Composable
internal fun ProfileBadge(profile: ProfileType) {
    val (icon, description) = when (profile) {
        ProfileType.PERSONAL -> return
        ProfileType.WORK -> Icons.Outlined.BusinessCenter to stringResource(R.string.work_app)
        ProfileType.PRIVATE -> Icons.Outlined.Lock to stringResource(R.string.private_app)
    }
    Spacer(Modifier.width(KoSpacing.S))
    Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(16.dp))
}

/**
 * The heading above work and Private Space apps, with the control to pause
 * or resume the work profile, or lock or unlock Private Space. The personal
 * section has no heading.
 */
@Composable
private fun ProfileSectionHeader(section: DrawerSection, onTogglePaused: (UserProfile) -> Unit) {
    val title = when (section.type) {
        ProfileType.PERSONAL -> return
        ProfileType.WORK -> stringResource(if (section.profile?.isPaused == true) R.string.work_paused else R.string.profile_work)
        ProfileType.PRIVATE -> stringResource(if (section.profile?.isPaused == true) R.string.private_space_locked else R.string.private_space)
    }
    val action = section.profile?.let { profile ->
        when (section.type) {
            ProfileType.WORK -> stringResource(if (profile.isPaused) R.string.resume else R.string.pause)
            else -> stringResource(if (profile.isPaused) R.string.unlock else R.string.lock)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = KoSpacing.L, end = KoSpacing.S, top = KoSpacing.M),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (action != null && section.profile != null) {
            KoButton(onClick = { onTogglePaused(section.profile) }, label = action, variant = KoButtonVariant.Text)
        }
    }
}

/** Renames an app; saving an empty name restores the app's own label. */
@Composable
private fun RenameAppDialog(app: InstalledApp, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var label by remember(app.id) { mutableStateOf(app.label) }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_app)) },
        text = {
            KoTextField(
                value = label,
                onValueChange = { label = it },
                supportingText = stringResource(R.string.empty_keeps_app_name),
            )
        },
        confirmButton = { KoButton(onClick = { onRename(label) }, label = stringResource(R.string.save), variant = KoButtonVariant.Primary) },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}

/** The app names' style, with whatever the app drawer's Advanced Appearance sets. */
@Composable
private fun drawerLabelStyle(): TextStyle {
    val text = LocalDrawerText.current
    var style = MaterialTheme.typography.titleMedium
    LocalCustomFonts.current.override(TextRole.SECTION_HEADER, text.font)?.let { style = style.copy(fontFamily = it) }
    text.textSize?.let { style = style.copy(fontSize = it.sp, lineHeight = (it + 6).sp) }
    return style
}
