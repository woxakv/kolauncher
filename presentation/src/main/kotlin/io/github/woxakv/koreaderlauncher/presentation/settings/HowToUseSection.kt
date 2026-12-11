package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/**
 * A guide to the whole launcher: what it is, how Home and the app drawer work, and how to set it
 * up with or without KOReader. Each step that is done in Settings links to its page. It has no
 * settings of its own.
 */
@Composable
fun HowToUseSection(
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSections(modifier) {
        SettingsScreenTitle("How to Use the Launcher")
        SettingsNote(
            "KoLauncher is a minimal launcher built with e-ink screens in mind: black and white, " +
                "no animations unless you want them, and few redraws. It works just as well on a " +
                "normal phone, and with or without KOReader.",
        )
        KoSection("Get Started") {
            Step(
                title = "Make it your Home app",
                supporting = "In Android's Settings, choose KoLauncher as the default Home app.",
            )
            KoDivider()
            Step(
                title = "Calm the screen",
                supporting = "Apply the E-ink preset for an e-ink screen, and pick the theme, text size and Accent.",
                onClick = { onOpenSection(SettingsSection.APPEARANCE) },
            )
        }
        KoSection("Home") {
            Step(
                title = "Pages and widgets",
                supporting = "Long-press Home to add a widget, then drag, resize or remove it. " +
                    "Swipe left or right to move between Pages.",
                onClick = { onOpenSection(SettingsSection.PAGES) },
            )
            KoDivider()
            Step(
                title = "Gestures",
                supporting = "Choose what the swipes past the first and last Page, swipe down and double-tap do.",
                onClick = { onOpenSection(SettingsSection.GESTURES) },
            )
        }
        KoSection("App Drawer") {
            Step(
                title = "Find an app",
                supporting = "Swipe up on Home, then type to search. Long-press an app to rename, hide or uninstall it.",
                onClick = { onOpenSection(SettingsSection.APP_DRAWER) },
            )
        }
        KoSection("With KOReader") {
            Step(
                title = "Show your reading",
                supporting = "Choose the KOReader and Books folders to use the Reading widgets, " +
                    "Stats and Vocabulary.",
                onClick = { onOpenSection(SettingsSection.SOURCES) },
            )
        }
        KoSection("Without KOReader") {
            Step(
                title = "Keep it minimal",
                supporting = "Leave the folders unchosen. Stats and Vocabulary stay hidden, and a Page " +
                    "of only a Clock and an App List is all you need.",
            )
        }
        KoSection("Keep Your Setup") {
            Step(
                title = "Back up",
                supporting = "Export your settings and Pages to a file, and import them on another device.",
                onClick = { onOpenSection(SettingsSection.BACKUP) },
            )
        }
    }
}

@Composable
private fun Step(title: String, supporting: String, onClick: (() -> Unit)? = null) {
    KoRow(
        title = title,
        supporting = supporting,
        onClick = onClick,
        trailing = onClick?.let {
            {
                Text(
                    "›",
                    style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
                    color = LocalKoColors.current.gray700,
                )
            }
        },
    )
}
