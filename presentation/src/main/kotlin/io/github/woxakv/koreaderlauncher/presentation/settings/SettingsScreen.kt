package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.text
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
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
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
enum class SettingsSection(@StringRes val title: Int, @StringRes val summary: Int) {
    SOURCES(R.string.settings_sources, R.string.settings_sources_summary),
    APPEARANCE(R.string.settings_appearance, R.string.settings_appearance_summary),
    LANGUAGE(R.string.settings_language, R.string.settings_language_summary),
    PAGES(R.string.settings_pages, R.string.settings_pages_summary),
    NAVIGATION(R.string.settings_navigation, R.string.settings_navigation_summary),
    GESTURES(R.string.settings_gestures, R.string.settings_gestures_summary),
    APP_DRAWER(R.string.settings_app_drawer, R.string.settings_app_drawer_summary),
    BACKUP(R.string.settings_backup, R.string.settings_backup_summary),
    HOW_TO_USE(R.string.settings_how_to_use, R.string.settings_how_to_use_summary),
    ABOUT(R.string.settings_about, R.string.settings_about_summary),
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
        SettingsScreenTitle(stringResource(R.string.settings))
        // Empty grants mean "not read yet", not "missing".
        if (state.grants[StorageTarget.KOREADER] == false) {
            Spacer(Modifier.height(KoSpacing.S))
            Text(
                stringResource(R.string.settings_koreader_missing),
                style = MaterialTheme.typography.styleFor(KoTextRole.Body),
                color = LocalKoColors.current.ink,
            )
        }
        Spacer(Modifier.height(KoSpacing.M))
        KoCard(Modifier.fillMaxWidth()) {
            SettingsSection.entries.forEachIndexed { index, section ->
                if (index > 0) KoDivider()
                KoRow(
                    title = stringResource(section.title),
                    supporting = stringResource(section.summary),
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
        KoButton(onClick = onBack, label = stringResource(R.string.settings_back), variant = KoButtonVariant.Text)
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
        SettingsScreenTitle(stringResource(R.string.sources_title))

        StorageFolderSection(
            title = stringResource(R.string.koreader_folder),
            changeLabel = stringResource(R.string.change_koreader_folder),
            chooseLabel = stringResource(R.string.choose_koreader_folder),
            granted = state.grants[StorageTarget.KOREADER] == true,
            hintUri = KOREADER_FOLDER_HINT_URI,
            onTreeSelected = { onTreeSelected(StorageTarget.KOREADER, it) },
            onRevoke = { onRevoke(StorageTarget.KOREADER) },
        )
        StorageFolderSection(
            title = stringResource(R.string.books_folder),
            changeLabel = stringResource(R.string.change_books_folder),
            chooseLabel = stringResource(R.string.choose_books_folder),
            granted = state.grants[StorageTarget.BOOKS] == true,
            hintUri = STORAGE_ROOT_HINT_URI,
            onTreeSelected = { onTreeSelected(StorageTarget.BOOKS, it) },
            onRevoke = { onRevoke(StorageTarget.BOOKS) },
        )

        if (!batteryOptimizationExempt) {
            KoSection(stringResource(R.string.background_refresh)) {
                KoRow(
                    title = stringResource(R.string.run_in_background),
                    supporting = stringResource(R.string.run_in_background_note),
                )
                KoDivider()
                Row(Modifier.padding(KoSpacing.S)) {
                    KoButton(
                        onClick = { context.startActivity(requestIgnoreBatteryOptimizationsIntent(context)) },
                        label = stringResource(R.string.allow_background_refresh),
                        variant = KoButtonVariant.Primary,
                    )
                }
            }
        }

        state.error?.let { error ->
            Text(
                error.text(context.resources),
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
    changeLabel: String,
    chooseLabel: String,
    granted: Boolean,
    hintUri: Uri?,
    onTreeSelected: (String) -> Unit,
    onRevoke: () -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onTreeSelected(uri.toString())
    }
    KoSection(title) {
        KoRow(title = stringResource(if (granted) R.string.folder_granted else R.string.folder_not_chosen))
        KoDivider()
        Row(Modifier.padding(KoSpacing.S)) {
            KoButton(
                onClick = { launcher.launch(hintUri) },
                label = if (granted) changeLabel else chooseLabel,
            )
            if (granted) {
                Spacer(Modifier.padding(start = KoSpacing.S))
                KoButton(onClick = onRevoke, label = stringResource(R.string.remove), variant = KoButtonVariant.Text)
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
        SettingsScreenTitle(stringResource(R.string.app_drawer_title))
        AppDrawerAppearanceRoute(verticalAlignment, onVerticalAlignmentSelected)
        KoSection(stringResource(R.string.keyboard)) {
            KoSwitchRow(
                title = stringResource(R.string.drawer_keyboard),
                checked = autoOpenKeyboard,
                onCheckedChange = onAutoOpenKeyboardChange,
            )
            KoDivider()
            KoSwitchRow(
                title = stringResource(R.string.drawer_single_match),
                checked = openSingleSearchMatch,
                onCheckedChange = onOpenSingleSearchMatchChange,
            )
        }
        KoSection(stringResource(R.string.app_icons)) {
            ChoiceRows(
                options = IconPosition.entries,
                selected = icons,
                label = { it.label },
                onSelect = onIconsChange,
            )
        }
        Row {
            KoButton(onClick = onOpenHiddenApps, label = stringResource(R.string.hidden_apps))
        }
    }
}
