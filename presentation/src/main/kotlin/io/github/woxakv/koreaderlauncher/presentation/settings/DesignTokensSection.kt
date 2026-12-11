package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes

/**
 * The Design tokens the user can edit: corner radius, border width and the size of each text role. Every screen, including
 * this one, follows them as soon as they change. Reset returns to the Hairline look.
 */
@Composable
fun DesignTokensSection(
    appearance: AppearanceSettings,
    onCornerRadiusStep: (steps: Int) -> Unit,
    onBorderWidthStep: (steps: Int) -> Unit,
    onShadowStep: (steps: Int) -> Unit,
    onTextSizeStep: (TextRole, steps: Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDefault = appearance.cornerRadiusDp == AppearanceSettings.DEFAULT_CORNER_RADIUS &&
        appearance.borderWidthDp == AppearanceSettings.DEFAULT_BORDER_WIDTH &&
        appearance.shadowDp == AppearanceSettings.DEFAULT_SHADOW &&
        appearance.textSizes.isDefault
    Column(modifier) {
        KoSection("Design Tokens") {
            StepperRow(
                title = "Corner radius",
                value = "${appearance.cornerRadiusDp} dp",
                description = if (appearance.cornerRadiusDp == 0) "Square corners." else null,
                canDecrease = appearance.cornerRadiusDp > AppearanceSettings.MIN_CORNER_RADIUS,
                canIncrease = appearance.cornerRadiusDp < AppearanceSettings.MAX_CORNER_RADIUS,
                onStep = onCornerRadiusStep,
            )
            KoDivider()
            StepperRow(
                title = "Border width",
                value = "${appearance.borderWidthDp} dp",
                description = if (appearance.borderWidthDp == 0) "No outlines around cards, buttons and dialogs." else null,
                canDecrease = appearance.borderWidthDp > AppearanceSettings.MIN_BORDER_WIDTH,
                canIncrease = appearance.borderWidthDp < AppearanceSettings.MAX_BORDER_WIDTH,
                onStep = onBorderWidthStep,
            )
            KoDivider()
            StepperRow(
                title = "Drop shadow",
                value = "${appearance.shadowDp} dp",
                description = if (appearance.shadowDp == 0) "No shadow under cards." else null,
                canDecrease = appearance.shadowDp > AppearanceSettings.MIN_SHADOW,
                canIncrease = appearance.shadowDp < AppearanceSettings.MAX_SHADOW,
                onStep = onShadowStep,
            )
            TextRole.entries.forEach { role ->
                KoDivider()
                StepperRow(
                    title = "${role.label} size",
                    value = "${appearance.textSizes[role]} sp",
                    description = null,
                    canDecrease = appearance.textSizes[role] > TextSizes.MIN_SP,
                    canIncrease = appearance.textSizes[role] < TextSizes.MAX_SP,
                    onStep = { onTextSizeStep(role, it) },
                )
            }
            if (!isDefault) {
                KoDivider()
                KoRow(
                    title = "Back to the default look",
                    supporting = "${AppearanceSettings.DEFAULT_CORNER_RADIUS} dp corners, a " +
                        "${AppearanceSettings.DEFAULT_BORDER_WIDTH} dp border and the default text sizes.",
                    trailing = { KoButton(onClick = onReset, label = "Reset", variant = KoButtonVariant.Text) },
                )
            }
        }
        SettingsNote("Text sizes stack on the Text size above. The E-ink preset does not change these. They are kept in a Backup.")
    }
}
