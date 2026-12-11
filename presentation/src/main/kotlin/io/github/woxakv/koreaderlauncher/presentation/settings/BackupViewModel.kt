package io.github.woxakv.koreaderlauncher.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.backup.BackupImportResult
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    data class Restored(val fontToChooseAgain: String?, val fontKept: Boolean = false) : BackupMessage
}

/**
 * The Backup section of Settings. A file picked for Import is read and checked first; only after
 * the user confirms is it applied.
 */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backup: BackupManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _message = MutableStateFlow<BackupMessage?>(null)
    val message: StateFlow<BackupMessage?> = _message.asStateFlow()

    private val _pendingImport = MutableStateFlow<String?>(null)

    /** True while a Backup file has been read and is waiting for the user to confirm replacing settings. */
    val confirmingImport: StateFlow<Boolean> get() = _confirming.asStateFlow()
    private val _confirming = MutableStateFlow(false)

    /** [uri] is where the user chose to save the Backup. */
    fun onExportTargetPicked(uri: String) {
        viewModelScope.launch {
            val text = backup.export()
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(Uri.parse(uri), "wt")!!.use { it.write(text.toByteArray()) }
                }.isSuccess
            }
            _message.value = if (saved) BackupMessage.Exported else BackupMessage.ExportFailed
        }
    }

    /** [uri] is the file the user picked to import. It is read now and applied on [onImportConfirmed]. */
    fun onImportFilePicked(uri: String) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uri))!!.use { it.readBytes().toString(Charsets.UTF_8) }
                }.getOrNull()
            }
            if (text == null) {
                _message.value = BackupMessage.ReadFailed
                return@launch
            }
            val rejected = backup.validate(text)
            if (rejected != null) {
                _message.value = rejected.toMessage()
                return@launch
            }
            _pendingImport.value = text
            _confirming.value = true
        }
    }

    fun onImportConfirmed() {
        val text = _pendingImport.value ?: return
        _pendingImport.value = null
        _confirming.value = false
        viewModelScope.launch {
            _message.value = when (val result = backup.import(text)) {
                is BackupImportResult.Restored -> BackupMessage.Restored(result.fontToChooseAgain, result.fontKept)
                is BackupImportResult.Rejected -> result.toMessage()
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
