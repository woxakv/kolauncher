package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection

/** The project's public repository: source code, releases and the issue tracker. */
const val PROJECT_REPO_URL = "https://github.com/woxakv/kolauncher"

/** Where the app comes from: its licence, the launcher it builds on, and where to report issues. */
@Composable
fun AboutSection(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val version = remember(context) { installedVersion(context) }
    SettingsSections(modifier) {
        SettingsScreenTitle(stringResource(R.string.about_title))
        KoSection(stringResource(R.string.version)) {
            KoRow(title = "KoLauncher " + (version ?: stringResource(R.string.version_unknown)))
        }
        KoSection(stringResource(R.string.licence)) {
            KoRow(
                title = stringResource(R.string.free_software),
                supporting = stringResource(R.string.licence_note),
            )
        }
        KoSection(stringResource(R.string.source_code)) {
            KoRow(
                title = PROJECT_REPO_URL.removePrefix("https://"),
                supporting = stringResource(R.string.source_code_note),
                onClick = { uriHandler.openUri(PROJECT_REPO_URL) },
            )
        }
    }
}

/** The version name this app was installed with, such as 1.1.0, or "unknown" if it can't be read. */
private fun installedVersion(context: Context): String? =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull()
