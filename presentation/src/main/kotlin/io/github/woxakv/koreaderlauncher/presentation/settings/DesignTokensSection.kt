package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoColourPickerDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwatch
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes

/** What the shadow rows call; each changes one control of the shadow style. */
class ShadowStyleActions(
    val onOffsetXStep: (steps: Int) -> Unit = {},
    val onOffsetYStep: (steps: Int) -> Unit = {},
    val onBlurStep: (steps: Int) -> Unit = {},
    val onBlurAuto: () -> Unit = {},
    val onColour: (Int?) -> Unit = {},
)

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
    shadowActions: ShadowStyleActions = ShadowStyleActions(),
) {
    val isDefault = appearance.cornerRadiusDp == AppearanceSettings.DEFAULT_CORNER_RADIUS &&
        appearance.borderWidthDp == AppearanceSettings.DEFAULT_BORDER_WIDTH &&
        appearance.shadowDp == AppearanceSettings.DEFAULT_SHADOW &&
        appearance.shadowStyle.isDefault &&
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
            if (appearance.shadowDp > 0) ShadowStyleRows(appearance, shadowActions)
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

/** Where, how blurred and in which colour the shadow falls; with none changed it stays the soft shadow. */
@Composable
private fun ShadowStyleRows(appearance: AppearanceSettings, actions: ShadowStyleActions) {
    val style = appearance.shadowStyle
    KoDivider()
    StepperRow(
        title = "Shadow right",
        value = "${style.offsetXDp} dp",
        description = null,
        canDecrease = style.offsetXDp > 0,
        canIncrease = style.offsetXDp < ShadowStyle.MAX_OFFSET,
        onStep = actions.onOffsetXStep,
    )
    KoDivider()
    StepperRow(
        title = "Shadow down",
        value = "${style.offsetYDp} dp",
        description = null,
        canDecrease = style.offsetYDp > 0,
        canIncrease = style.offsetYDp < ShadowStyle.MAX_OFFSET,
        onStep = actions.onOffsetYStep,
    )
    KoDivider()
    val blur = style.blurFor(appearance.shadowDp)
    StepperRow(
        title = "Shadow blur",
        value = if (style.blurDp == null) "Auto ($blur dp)" else "$blur dp",
        description = if (blur == 0 && !style.isDefault) "A hard edge." else null,
        canDecrease = blur > 0,
        canIncrease = blur < ShadowStyle.MAX_BLUR,
        onStep = actions.onBlurStep,
    )
    if (style.blurDp != null) {
        KoDivider()
        KoRow(
            title = "Blur follows the shadow size",
            trailing = { KoButton(onClick = actions.onBlurAuto, label = "Auto", variant = KoButtonVariant.Text) },
        )
    }
    KoDivider()
    ShadowColourRow(style.color, actions.onColour)
}

@Composable
private fun ShadowColourRow(colour: Int?, onColour: (Int?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val colors = LocalKoColors.current
    val shown = colour ?: (colors.ink.toArgb() and 0xFFFFFF)
    KoRow(
        title = "Shadow colour",
        supporting = if (colour == null) "Ink" else AccentResolver.formatHex(colour),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .padding(end = KoSpacing.S)
                        .size(32.dp)
                        .background(Color(AccentResolver.opaque(shown)), CircleShape)
                        .border(BorderStroke(1.dp, colors.gray500), CircleShape),
                ) {}
                KoButton(onClick = { picking = true }, label = "Choose")
                if (colour != null) KoButton(onClick = { onColour(null) }, label = "Reset", variant = KoButtonVariant.Text)
            }
        },
    )
    if (picking) {
        KoColourPickerDialog(
            title = "Shadow colour",
            initial = shown,
            swatches = listOf(
                KoSwatch("Black", 0x000000),
                KoSwatch("Dark gray", 0x333333),
                KoSwatch("Gray", 0x808080),
                KoSwatch("Light gray", 0xBFBFBF),
            ),
            onConfirm = {
                picking = false
                onColour(it)
            },
            onDismiss = { picking = false },
        )
    }
}
