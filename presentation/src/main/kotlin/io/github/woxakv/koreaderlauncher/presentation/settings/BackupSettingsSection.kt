package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.presentation.R
import android.content.ActivityNotFoundException
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.android.EntryPointAccessors
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.LauncherWidgetHostEntryPoint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection

private const val BACKUP_FILE_NAME = "kolauncher-backup.json"

/** [BackupSettingsSection] wired to its ViewModel, for Settings' Backup slot. */
@Composable
fun BackupSettingsRoute(modifier: Modifier = Modifier) {
    val viewModel: BackupViewModel = hiltViewModel()
    val message by viewModel.message.collectAsState()
    val confirmingImport by viewModel.confirmingImport.collectAsState()
    val replacesWidgets by viewModel.replacesWidgets.collectAsState()
    WidgetPermissionDialog(viewModel)

    BackupSettingsSection(
        message = message,
        confirmingImport = confirmingImport,
        replacesWidgets = replacesWidgets,
        onExportTargetPicked = viewModel::onExportTargetPicked,
        onImportFilePicked = viewModel::onImportFilePicked,
        onImportConfirmed = viewModel::onImportConfirmed,
        onImportCancelled = viewModel::onImportCancelled,
        onMessageDismissed = viewModel::onMessageDismissed,
        modifier = modifier,
    )
}

/** Shows Android's "allow creating widgets" dialog when putting a widget back needs it. */
@Composable
private fun WidgetPermissionDialog(viewModel: BackupViewModel) {
    val request by viewModel.permissionRequest.collectAsState()
    val context = LocalContext.current
    val host = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, LauncherWidgetHostEntryPoint::class.java)
            .launcherWidgetHost()
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onPermissionResult()
    }

    LaunchedEffect(request) {
        val asked = request ?: return@LaunchedEffect
        viewModel.onPermissionRequestLaunched()
        try {
            launcher.launch(host.bindPermissionIntent(asked.appWidgetId, asked.provider))
        } catch (_: ActivityNotFoundException) {
            viewModel.onPermissionResult()
        }
    }
}

/**
 * Export saves a Backup file where the user chooses; Import opens one with the system file picker,
 * then asks before replacing the current settings.
 */
@Composable
fun BackupSettingsSection(
    message: BackupMessage?,
    confirmingImport: Boolean,
    onExportTargetPicked: (String) -> Unit,
    onImportFilePicked: (String) -> Unit,
    onImportConfirmed: () -> Unit,
    onImportCancelled: () -> Unit,
    onMessageDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    replacesWidgets: Boolean = false,
) {
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let { onExportTargetPicked(it.toString()) } }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { onImportFilePicked(it.toString()) } }

    SettingsSections(modifier) {
        SettingsScreenTitle(stringResource(R.string.backup_title))
        SettingsNote(stringResource(R.string.backup_note))
        KoSection(stringResource(R.string.backup_file)) {
            KoRow(
                title = stringResource(R.string.export),
                supporting = stringResource(R.string.export_note),
                trailing = {
                    KoButton(
                        onClick = { exportPicker.launch(BACKUP_FILE_NAME) },
                        label = stringResource(R.string.export),
                        variant = KoButtonVariant.Primary,
                    )
                },
            )
            KoDivider()
            KoRow(
                title = stringResource(R.string.import_backup),
                supporting = stringResource(R.string.import_note),
                trailing = {
                    KoButton(
                        onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        label = stringResource(R.string.import_backup),
                    )
                },
            )
        }
    }

    if (confirmingImport) {
        KoDialog(
            onDismissRequest = onImportCancelled,
            title = { Text(stringResource(R.string.replace_settings)) },
            text = {
                val note = stringResource(R.string.import_replaces)
                val widgets = stringResource(R.string.import_replaces_widgets)
                Text(if (replacesWidgets) "$note $widgets" else note)
            },
            confirmButton = { KoButton(onClick = onImportConfirmed, label = stringResource(R.string.replace), variant = KoButtonVariant.Primary) },
            dismissButton = { KoButton(onClick = onImportCancelled, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
        )
    }

    message?.let {
        KoDialog(
            onDismissRequest = onMessageDismissed,
            title = { Text(it.title()) },
            text = { Text(it.text(LocalContext.current.resources)) },
            confirmButton = { KoButton(onClick = onMessageDismissed, label = stringResource(R.string.ok), variant = KoButtonVariant.Primary) },
        )
    }
}

@Composable
private fun BackupMessage.title(): String = stringResource(
    when (this) {
        BackupMessage.Exported -> R.string.backup_saved_title
        BackupMessage.ExportFailed -> R.string.backup_not_saved_title
        is BackupMessage.Restored -> R.string.backup_imported_title
        else -> R.string.backup_not_imported_title
    },
)

private fun BackupMessage.text(resources: Resources): String = when (this) {
    BackupMessage.Exported -> resources.getString(R.string.backup_saved)
    BackupMessage.ExportFailed -> resources.getString(R.string.backup_not_written)
    BackupMessage.ReadFailed -> resources.getString(R.string.backup_unreadable)
    BackupMessage.NotABackup -> resources.getString(R.string.backup_not_one)
    is BackupMessage.TooNew -> resources.getString(R.string.backup_too_new, version)
    BackupMessage.Damaged -> resources.getString(R.string.backup_damaged)
    BackupMessage.WriteFailed -> resources.getString(R.string.backup_not_applied)
    is BackupMessage.Restored -> listOfNotNull(
        resources.getString(R.string.backup_restored),
        resources.getString(R.string.backup_choose_background).takeIf { chooseBackground },
        missingFonts.takeIf { it.isNotEmpty() }?.let { resources.getString(R.string.backup_missing_fonts, it.joinToString()) },
        missingWidgets.takeIf { it.isNotEmpty() }?.let { resources.getString(R.string.backup_missing_widgets, it.joinToString()) },
    ).joinToString(" ")
}
