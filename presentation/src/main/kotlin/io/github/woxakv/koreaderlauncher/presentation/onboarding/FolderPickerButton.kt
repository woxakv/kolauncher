package io.github.woxakv.koreaderlauncher.presentation.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant

@Composable
fun FolderPickerButton(
    label: String,
    onTreeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialUri: Uri? = null,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onTreeSelected(uri.toString())
    }

    KoButton(
        onClick = { launcher.launch(initialUri) },
        label = label,
        modifier = modifier,
        variant = KoButtonVariant.Secondary,
    )
}
