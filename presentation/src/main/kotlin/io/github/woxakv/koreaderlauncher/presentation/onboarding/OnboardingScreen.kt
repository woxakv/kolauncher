package io.github.woxakv.koreaderlauncher.presentation.onboarding

import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.text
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
        Text(stringResource(R.string.welcome), style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle))
        Spacer(Modifier.height(KoSpacing.M))
        Text(
            stringResource(R.string.onboarding_intro),
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
        )

        Spacer(Modifier.height(KoSpacing.L))
        StorageGrantSection(
            index = 1,
            target = StorageTarget.KOREADER,
            name = "koreader",
            qualifierSuffix = stringResource(R.string.optional_koreader),
            granted = koreaderAccessGranted,
            hintUri = KOREADER_FOLDER_HINT_URI,
            onTreeSelected = onTreeSelected,
        )

        Spacer(Modifier.height(KoSpacing.L))
        StorageGrantSection(
            index = 2,
            target = StorageTarget.BOOKS,
            name = "Books",
            qualifierSuffix = stringResource(R.string.optional_books),
            granted = booksAccessGranted,
            hintUri = STORAGE_ROOT_HINT_URI,
            onTreeSelected = onTreeSelected,
        )

        Spacer(Modifier.height(KoSpacing.L))
        Text(stringResource(R.string.home_app_heading), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        if (isDefaultLauncher) {
            Text(stringResource(R.string.is_home_app), style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
        } else {
            Text(
                stringResource(R.string.make_home_app),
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
                label = stringResource(R.string.set_home_app),
                variant = KoButtonVariant.Secondary,
            )
        }

        Spacer(Modifier.height(KoSpacing.L))
        Text(stringResource(R.string.eink_heading), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
        Spacer(Modifier.height(KoSpacing.S))
        KoCheckRow(
            title = stringResource(R.string.use_eink),
            supporting = stringResource(R.string.use_eink_note),
            checked = einkPresetSelected,
            onCheckedChange = onEinkPresetSelectedChange,
        )

        state.error?.let { error ->
            Spacer(Modifier.height(KoSpacing.M))
            Text(error.text(LocalContext.current.resources), style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
        }

        Spacer(Modifier.height(KoSpacing.L))
        KoButton(
            onClick = onContinue,
            label = stringResource(continueLabel(koreaderAccessGranted, booksAccessGranted)),
            variant = KoButtonVariant.Primary,
        )
    }
}

/** The label of the one button that leaves Onboarding. The KOReader folder is optional. */
@StringRes
internal fun continueLabel(koreaderAccessGranted: Boolean, booksAccessGranted: Boolean): Int = when {
    !koreaderAccessGranted -> R.string.skip_for_now
    booksAccessGranted -> R.string.continue_label
    else -> R.string.continue_without_covers
}
