package io.github.woxakv.koreaderlauncher.presentation.settings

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

    BackupSettingsSection(
        message = message,
        confirmingImport = confirmingImport,
        onExportTargetPicked = viewModel::onExportTargetPicked,
        onImportFilePicked = viewModel::onImportFilePicked,
        onImportConfirmed = viewModel::onImportConfirmed,
        onImportCancelled = viewModel::onImportCancelled,
        onMessageDismissed = viewModel::onMessageDismissed,
        modifier = modifier,
    )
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
) {
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let { onExportTargetPicked(it.toString()) } }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { onImportFilePicked(it.toString()) } }

    SettingsSections(modifier) {
        SettingsScreenTitle("Backup")
        SettingsNote(
            "A Backup holds your appearance and gesture settings and your Pages with their " +
                "Launcher widgets. It does not hold Hosted widgets, folder access, the font, " +
                "the background picture, hidden apps or Reading widget settings.",
        )
        KoSection("Backup File") {
            KoRow(
                title = "Export",
                supporting = "Save your settings and Pages to a file.",
                trailing = {
                    KoButton(
                        onClick = { exportPicker.launch(BACKUP_FILE_NAME) },
                        label = "Export",
                        variant = KoButtonVariant.Primary,
                    )
                },
            )
            KoDivider()
            KoRow(
                title = "Import",
                supporting = "Replace your settings and Pages with a Backup file.",
                trailing = {
                    KoButton(
                        onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        label = "Import",
                    )
                },
            )
        }
    }

    if (confirmingImport) {
        KoDialog(
            onDismissRequest = onImportCancelled,
            title = { Text("Replace Current Settings") },
            text = {
                Text("Importing replaces your appearance, gestures and Pages with the ones in this Backup.")
            },
            confirmButton = { KoButton(onClick = onImportConfirmed, label = "Replace", variant = KoButtonVariant.Primary) },
            dismissButton = { KoButton(onClick = onImportCancelled, label = "Cancel", variant = KoButtonVariant.Text) },
        )
    }

    message?.let {
        KoDialog(
            onDismissRequest = onMessageDismissed,
            title = { Text(it.title()) },
            text = { Text(it.text()) },
            confirmButton = { KoButton(onClick = onMessageDismissed, label = "OK", variant = KoButtonVariant.Primary) },
        )
    }
}

private fun BackupMessage.title(): String = when (this) {
    BackupMessage.Exported -> "Backup Saved"
    BackupMessage.ExportFailed -> "Couldn't Save the Backup"
    is BackupMessage.Restored -> "Backup Imported"
    else -> "Couldn't Import"
}

private fun BackupMessage.text(): String = when (this) {
    BackupMessage.Exported -> "Your Backup file was saved."
    BackupMessage.ExportFailed -> "The file could not be written. Nothing was saved."
    BackupMessage.ReadFailed -> "That file could not be read. Nothing was changed."
    BackupMessage.NotABackup -> "That file is not a KoLauncher Backup. Nothing was changed."
    is BackupMessage.TooNew ->
        "That Backup was made by a newer KoLauncher (Backup version $version). Update KoLauncher to import it. Nothing was changed."
    BackupMessage.Damaged -> "That Backup is damaged or incomplete. Nothing was changed."
    BackupMessage.WriteFailed -> "Your settings could not be saved. Nothing was changed."
    is BackupMessage.Restored -> buildString {
        append("Your appearance, gestures and Pages were replaced. Hosted widgets stay as they are. ")
        append("Folder access is not in a Backup: grant the folders again. ")
        append("Apps chosen in Launcher widgets from another profile or device may need choosing again. ")
        when {
            fontKept -> append("The font you already chose on this device was kept.")
            fontToChooseAgain != null ->
                append("Choose the font ($fontToChooseAgain) again; the system font is used until then.")
            else -> append("The font is not in a Backup either; choose it again if you use one.")
        }
    }
}
