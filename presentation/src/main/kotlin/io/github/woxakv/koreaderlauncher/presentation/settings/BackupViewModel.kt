package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.backup.BackupImportResult
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetRestoreStep
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetRestorer
import javax.inject.Inject

/** What the Backup section tells the user after Export or Import. */
sealed interface BackupMessage {
    data object Exported : BackupMessage
    data object ExportFailed : BackupMessage
    data object ReadFailed : BackupMessage
    data object NotABackup : BackupMessage
    data class TooNew(val version: Int) : BackupMessage
    data object Damaged : BackupMessage
    data object WriteFailed : BackupMessage
    data class Restored(
        val missingFonts: List<String> = emptyList(),
        val chooseBackground: Boolean = false,
        val missingWidgets: List<String> = emptyList(),
    ) : BackupMessage
}

/**
 * The Backup section of Settings. A file picked for Import is read and checked first; only after
 * the user confirms is it applied, and its widgets then put back one at a time.
 */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backup: BackupManager,
    private val files: BackupFiles,
    private val restorer: WidgetRestorer,
) : ViewModel() {

    private val _message = MutableStateFlow<BackupMessage?>(null)
    val message: StateFlow<BackupMessage?> = _message.asStateFlow()

    private val _pendingImport = MutableStateFlow<String?>(null)

    /** True while a Backup file has been read and is waiting for the user to confirm replacing settings. */
    val confirmingImport: StateFlow<Boolean> get() = _confirming.asStateFlow()
    private val _confirming = MutableStateFlow(false)

    /** Whether the Backup waiting to be confirmed also replaces this device's widgets. */
    val replacesWidgets: StateFlow<Boolean> get() = _replacesWidgets.asStateFlow()
    private val _replacesWidgets = MutableStateFlow(false)

    /** Set while the screen has to ask for Android's permission to add widgets. */
    val permissionRequest: StateFlow<WidgetRestoreStep.AskPermission?> get() = _permissionRequest.asStateFlow()
    private val _permissionRequest = MutableStateFlow<WidgetRestoreStep.AskPermission?>(null)

    /** What the import already has to report, while its widgets are still going back. */
    private var restoring: BackupImportResult.Restored? = null

    /** [uri] is where the user chose to save the Backup. */
    fun onExportTargetPicked(uri: String) {
        viewModelScope.launch {
            val saved = files.write(uri, backup.export())
            _message.value = if (saved) BackupMessage.Exported else BackupMessage.ExportFailed
        }
    }

    /** [uri] is the file the user picked to import. It is read now and applied on [onImportConfirmed]. */
    fun onImportFilePicked(uri: String) {
        viewModelScope.launch {
            val text = files.read(uri)
            if (text == null) {
                _message.value = BackupMessage.ReadFailed
                return@launch
            }
            val rejected = backup.validate(text)
            if (rejected != null) {
                _message.value = rejected.toMessage()
                return@launch
            }
            _replacesWidgets.value = backup.replacesWidgets(text)
            _pendingImport.value = text
            _confirming.value = true
        }
    }

    fun onImportConfirmed() {
        val text = _pendingImport.value ?: return
        _pendingImport.value = null
        _confirming.value = false
        viewModelScope.launch {
            when (val result = backup.import(text)) {
                is BackupImportResult.Restored -> {
                    restoring = result
                    proceed(restorer.start(result.widgets))
                }
                is BackupImportResult.Rejected -> _message.value = result.toMessage()
            }
        }
    }

    /** The screen has shown the permission dialog for [permissionRequest]. */
    fun onPermissionRequestLaunched() {
        _permissionRequest.value = null
    }

    fun onPermissionResult() {
        viewModelScope.launch { proceed(restorer.onPermissionResult()) }
    }

    private fun proceed(step: WidgetRestoreStep) {
        when (step) {
            is WidgetRestoreStep.AskPermission -> _permissionRequest.value = step
            is WidgetRestoreStep.Finished -> {
                val result = restoring ?: return
                restoring = null
                _message.value = BackupMessage.Restored(result.missingFonts, result.chooseBackground, step.missing)
            }
        }
    }

    fun onImportCancelled() {
        _pendingImport.value = null
        _confirming.value = false
    }

    fun onMessageDismissed() {
        _message.value = null
    }

    private fun BackupImportResult.Rejected.toMessage(): BackupMessage = when (this) {
        BackupImportResult.NotABackup -> BackupMessage.NotABackup
        is BackupImportResult.TooNew -> BackupMessage.TooNew(version)
        BackupImportResult.Damaged -> BackupMessage.Damaged
        BackupImportResult.WriteFailed -> BackupMessage.WriteFailed
    }
}
