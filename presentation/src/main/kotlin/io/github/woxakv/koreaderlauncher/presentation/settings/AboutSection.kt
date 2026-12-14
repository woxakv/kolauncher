package io.github.woxakv.koreaderlauncher.presentation.settings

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
        SettingsScreenTitle("About")
        KoSection("Version") {
            KoRow(title = "KoLauncher $version")
        }
        KoSection("Licence") {
            KoRow(
                title = "Free software",
                supporting = "KoLauncher is free software under the GNU General Public License v3. " +
                    "Its launcher builds on Olauncher by tanujnotes, also GPLv3.",
            )
        }
        KoSection("Source Code") {
            KoRow(
                title = PROJECT_REPO_URL.removePrefix("https://"),
                supporting = "Source code, releases and issue reports",
                onClick = { uriHandler.openUri(PROJECT_REPO_URL) },
            )
        }
    }
}

/** The version name this app was installed with, such as 1.1.0, or "unknown" if it can't be read. */
private fun installedVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull()
        ?: "unknown"
