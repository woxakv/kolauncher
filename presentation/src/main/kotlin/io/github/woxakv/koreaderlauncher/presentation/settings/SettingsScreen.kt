package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.volumekeys.volumeKeyScroll
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoCard
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.presentation.apps.label
import io.github.woxakv.koreaderlauncher.presentation.navigation.StorageGrantUiState
import io.github.woxakv.koreaderlauncher.presentation.onboarding.KOREADER_FOLDER_HINT_URI
import io.github.woxakv.koreaderlauncher.presentation.onboarding.STORAGE_ROOT_HINT_URI

/** The sub-pages of Settings, in the order the Settings list shows them. */
enum class SettingsSection(val title: String, val summary: String) {
    SOURCES("Reading Sources", "KOReader and Books folders"),
    APPEARANCE("Appearance", "Theme, font, background, E-ink preset"),
    PAGES("Pages & Widgets", "Grid, margins, Pages, add widgets"),
    NAVIGATION("Navigation Bar", "Tabs, order, names, show on Home"),
    GESTURES("Gestures", "Swipes, double-tap, status bar"),
    APP_DRAWER("App Drawer", "Background, label alignment, icons, keyboard, hidden apps"),
    BACKUP("Backup", "Export and import your settings and Pages"),
    HOW_TO_USE("How to Use the Launcher", "Home, app drawer, gestures, with or without KOReader"),
    ABOUT("About", "Licence and source code"),
}

/** The Settings tab: one row per sub-page. */
@Composable
fun SettingsScreen(
    state: StorageGrantUiState,
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .volumeKeyScroll(scroll)
            .verticalScroll(scroll)
            .padding(KoSpacing.M),
    ) {
        SettingsScreenTitle("Settings")
        // Empty grants mean "not read yet", not "missing".
        if (state.grants[StorageTarget.KOREADER] == false) {
            Spacer(Modifier.height(KoSpacing.S))
            Text(
                "The KOReader folder is not chosen. Choose it under Reading Sources to use " +
                    "Reading widgets, Stats and Vocabulary.",
                style = MaterialTheme.typography.styleFor(KoTextRole.Body),
                color = LocalKoColors.current.ink,
            )
        }
        Spacer(Modifier.height(KoSpacing.M))
        KoCard(Modifier.fillMaxWidth()) {
            SettingsSection.entries.forEachIndexed { index, section ->
                if (index > 0) KoDivider()
                KoRow(
                    title = section.title,
                    supporting = section.summary,
                    onClick = { onOpenSection(section) },
                    trailing = {
                        Text("›", style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle), color = LocalKoColors.current.gray700)
                    },
                )
            }
        }
    }
}

/** One Settings sub-page: a way back to the list, then its scrolling [content]. */
@Composable
fun SettingsSubPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .volumeKeyScroll(scroll)
            .verticalScroll(scroll)
            .padding(KoSpacing.M),
    ) {
        KoButton(onClick = onBack, label = "‹ Settings", variant = KoButtonVariant.Text)
        Spacer(Modifier.height(KoSpacing.S))
        content()
    }
}

/** The folders each Reading source is read from, and background refresh. */
@Composable
fun ReadingSourcesSettings(
    state: StorageGrantUiState,
    onTreeSelected: (StorageTarget, String) -> Unit,
    onRevoke: (StorageTarget) -> Unit,
) {
    val context = LocalContext.current

    // Settings-only, not part of StorageGrantUiState: battery-optimization
    // exemption isn't a storage grant and isn't shared with Onboarding (see
    // plan 015's near-duplicate-screens rationale in SettingsViewModel.kt).
    // Checked directly from the platform here rather than threaded through
    // SettingsViewModel, matching how FolderPickerButton/KoreaderLauncher
    // already do platform-tied work (Context/Intent) straight in the
    // presentation layer rather than behind a domain use case.
    var batteryOptimizationExempt by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryOptimizationExempt = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsSections {
        SettingsScreenTitle("Reading Sources")

        StorageFolderSection(
            title = "KOReader Folder",
            name = "koreader",
            granted = state.grants[StorageTarget.KOREADER] == true,
            hintUri = KOREADER_FOLDER_HINT_URI,
            onTreeSelected = { onTreeSelected(StorageTarget.KOREADER, it) },
            onRevoke = { onRevoke(StorageTarget.KOREADER) },
        )
        StorageFolderSection(
            title = "Books Folder",
            name = "Books",
            granted = state.grants[StorageTarget.BOOKS] == true,
            hintUri = STORAGE_ROOT_HINT_URI,
            onTreeSelected = { onTreeSelected(StorageTarget.BOOKS, it) },
            onRevoke = { onRevoke(StorageTarget.BOOKS) },
        )

        if (!batteryOptimizationExempt) {
            KoSection("Background Refresh") {
                KoRow(
                    title = "Run in the background",
                    supporting = "Allow this app to run in the background so the widget keeps " +
                        "updating reliably, even when it isn't open.",
                )
                KoDivider()
                Row(Modifier.padding(KoSpacing.S)) {
                    KoButton(
                        onClick = { context.startActivity(requestIgnoreBatteryOptimizationsIntent(context)) },
                        label = "Allow Background Refresh",
                        variant = KoButtonVariant.Primary,
                    )
                }
            }
        }

        state.error?.let { error ->
            Text(
                error,
                style = MaterialTheme.typography.styleFor(KoTextRole.Body),
                color = LocalKoColors.current.ink,
            )
        }
    }
}

/** One folder grant: its state, a button to choose or change it, and Remove once granted. */
@Composable
private fun StorageFolderSection(
    title: String,
    name: String,
    granted: Boolean,
    hintUri: Uri?,
    onTreeSelected: (String) -> Unit,
    onRevoke: () -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onTreeSelected(uri.toString())
    }
    KoSection(title) {
        KoRow(title = if (granted) "Granted" else "Not chosen")
        KoDivider()
        Row(Modifier.padding(KoSpacing.S)) {
            KoButton(
                onClick = { launcher.launch(hintUri) },
                label = if (granted) "Change $name Folder" else "Choose $name Folder",
            )
            if (granted) {
                Spacer(Modifier.padding(start = KoSpacing.S))
                KoButton(onClick = onRevoke, label = "Remove", variant = KoButtonVariant.Text)
            }
        }
    }
}

/** How the app drawer behaves, and the apps hidden from it. */
@Composable
fun AppDrawerSettings(
    autoOpenKeyboard: Boolean,
    onAutoOpenKeyboardChange: (Boolean) -> Unit,
    onOpenHiddenApps: () -> Unit,
    icons: IconPosition,
    onIconsChange: (IconPosition) -> Unit,
    verticalAlignment: VerticalAlignment = VerticalAlignment.TOP,
    onVerticalAlignmentSelected: (VerticalAlignment) -> Unit = {},
    openSingleSearchMatch: Boolean = false,
    onOpenSingleSearchMatchChange: (Boolean) -> Unit = {},
) {
    SettingsSections {
        SettingsScreenTitle("App Drawer")
        AppDrawerAppearanceRoute(verticalAlignment, onVerticalAlignmentSelected)
        KoSection("Keyboard") {
            KoSwitchRow(
                title = "Open the keyboard when the app drawer opens",
                checked = autoOpenKeyboard,
                onCheckedChange = onAutoOpenKeyboardChange,
            )
            KoDivider()
            KoSwitchRow(
                title = "Open the app when search leaves only one",
                checked = openSingleSearchMatch,
                onCheckedChange = onOpenSingleSearchMatchChange,
            )
        }
        KoSection("App Icons") {
            ChoiceRows(
                options = IconPosition.entries,
                selected = icons,
                label = { it.label },
                onSelect = onIconsChange,
            )
        }
        Row {
            KoButton(onClick = onOpenHiddenApps, label = "Hidden Apps")
        }
    }
}
