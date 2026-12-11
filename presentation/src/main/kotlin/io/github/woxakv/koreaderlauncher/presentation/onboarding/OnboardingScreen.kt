package io.github.woxakv.koreaderlauncher.presentation.onboarding

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoCheckRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.presentation.navigation.StorageGrantUiState

@Composable
fun OnboardingScreen(
    state: StorageGrantUiState,
    isDefaultLauncher: Boolean,
    einkPresetSelected: Boolean,
    onEinkPresetSelectedChange: (Boolean) -> Unit,
    onTreeSelected: (StorageTarget, String) -> Unit,
    onResumed: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // The result is deliberately ignored: onResumed re-reads the home role
    // when the system dialog or Settings page hands control back.
    val homeAppLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { onResumed() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResumed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val koreaderAccessGranted = state.grants[StorageTarget.KOREADER] == true
    val booksAccessGranted = state.grants[StorageTarget.BOOKS] == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(KoSpacing.M),
    ) {
        Text("Welcome", style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
        Spacer(Modifier.height(KoSpacing.M))
        Text(
            "KoLauncher works as a plain launcher on its own. To show your reading, it can " +
                "read the koreader folder for your reading stats, and your Books folder for " +
                "cover art. Android won't let us grant both at once, so pick them separately " +
                "below, or skip them and choose them later in Settings.",
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
        )

        Spacer(Modifier.height(KoSpacing.L))
        StorageGrantSection(
            index = 1,
            target = StorageTarget.KOREADER,
            name = "koreader",
            qualifierSuffix = "(optional, for Reading widgets, Stats and Vocabulary)",
            granted = koreaderAccessGranted,
            hintUri = KOREADER_FOLDER_HINT_URI,
            onTreeSelected = onTreeSelected,
        )

        Spacer(Modifier.height(KoSpacing.L))
        StorageGrantSection(
            index = 2,
            target = StorageTarget.BOOKS,
            name = "Books",
            qualifierSuffix = "(optional, for cover art)",
            granted = booksAccessGranted,
            hintUri = STORAGE_ROOT_HINT_URI,
            onTreeSelected = onTreeSelected,
        )

        Spacer(Modifier.height(KoSpacing.L))
        Text("3. Home App (Recommended)", style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        if (isDefaultLauncher) {
            Text("KoLauncher is your home app.", style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
        } else {
            Text(
                "Make KoLauncher your home app so pressing Home brings you here.",
                style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            )
            Spacer(Modifier.height(KoSpacing.S))
            KoButton(
                onClick = {
                    try {
                        homeAppLauncher.launch(homeAppRequestIntent(context))
                    } catch (_: ActivityNotFoundException) {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    }
                },
                label = "Set as Home App",
                variant = KoButtonVariant.Secondary,
            )
        }

        Spacer(Modifier.height(KoSpacing.L))
        Text("4. E-ink Preset", style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        KoCheckRow(
            title = "Use the E-ink Preset",
            supporting = "Reduced animations, a solid background, the Light theme and bold text. " +
                "You can change each of these later in Settings.",
            checked = einkPresetSelected,
            onCheckedChange = onEinkPresetSelectedChange,
        )

        state.error?.let { error ->
            Spacer(Modifier.height(KoSpacing.M))
            Text(error, style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
        }

        Spacer(Modifier.height(KoSpacing.L))
        KoButton(
            onClick = onContinue,
            label = continueLabel(koreaderAccessGranted, booksAccessGranted),
            variant = KoButtonVariant.Primary,
        )
    }
}

/** The label of the one button that leaves Onboarding. The KOReader folder is optional. */
internal fun continueLabel(koreaderAccessGranted: Boolean, booksAccessGranted: Boolean): String = when {
    !koreaderAccessGranted -> "Skip For Now"
    booksAccessGranted -> "Continue"
    else -> "Continue Without Cover Art"
}
