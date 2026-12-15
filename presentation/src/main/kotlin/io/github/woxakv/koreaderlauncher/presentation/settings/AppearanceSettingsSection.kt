package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoStepper
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearancePreset
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
import io.github.woxakv.koreaderlauncher.domain.appearance.matchingSaved
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import kotlin.math.roundToInt

/**
 * Font MIME types are registered inconsistently across file managers, so octet-stream is
 * accepted too; the store checks the extension and that the file parses.
 */
private val FONT_MIME_TYPES = arrayOf(
    "font/ttf",
    "font/otf",
    "application/x-font-ttf",
    "application/x-font-opentype",
    "application/octet-stream",
)

/** The Appearance settings: the E-ink preset, theme, accent, transparency, font, bold, text size, animations. */
@Composable
fun AppearanceSettingsSection(
    appearance: AppearanceSettings,
    fontRejected: Boolean,
    onThemeSelected: (ThemeMode) -> Unit,
    onHomeBackgroundOpacityStep: (steps: Int) -> Unit,
    onFontPicked: (uri: String) -> Unit,
    onResetFont: () -> Unit,
    onBoldTextChange: (Boolean) -> Unit,
    onTextScaleStep: (steps: Int) -> Unit,
    onReduceAnimationsChange: (Boolean) -> Unit,
    onApplyEinkPreset: () -> Unit,
    modifier: Modifier = Modifier,
    onSlideBetweenPagesChange: (Boolean) -> Unit = {},
    onReadingTextSizeSelected: (ReadingTextSize) -> Unit = {},
    onPaperChange: (dark: Boolean, color: Int?) -> Unit = { _, _ -> },
    onInkChange: (dark: Boolean, color: Int?) -> Unit = { _, _ -> },
    onFixContrast: (dark: Boolean) -> Unit = {},
    onCardFillChange: (dark: Boolean, color: Int?) -> Unit = { _, _ -> },
    onFixCardContrast: (dark: Boolean) -> Unit = {},
    onCornerRadiusStep: (steps: Int) -> Unit = {},
    onBorderWidthStep: (steps: Int) -> Unit = {},
    onTextSizeStep: (TextRole, steps: Int) -> Unit = { _, _ -> },
    onResetDesignTokens: () -> Unit = {},
    imageRejected: Boolean = false,
    onBackgroundImagePicked: (uri: String) -> Unit = {},
    onRemoveBackgroundImage: () -> Unit = {},
    accentSection: @Composable () -> Unit = {},
    canUndoPreset: Boolean = false,
    onApplyPreset: (AppearancePreset) -> Unit = {},
    onUndoPreset: () -> Unit = {},
    onApplySavedPreset: (SavedPreset) -> Unit = {},
    onSaveCurrentLook: (String) -> Unit = {},
    onDeleteSavedPreset: (String) -> Unit = {},
    onShadowStep: (steps: Int) -> Unit = {},
    shadowActions: ShadowStyleActions = ShadowStyleActions(),
) {
    var savingLook by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onBackgroundImagePicked(uri.toString())
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onFontPicked(uri.toString())
    }

    if (savingLook) {
        SaveLookDialog(
            onSave = { onSaveCurrentLook(it); savingLook = false },
            onDismiss = { savingLook = false },
        )
    }

    SettingsSections(modifier) {
        SettingsScreenTitle("Appearance")

        KoSection("Presets") {
            val current = AppearancePreset.matching(appearance)
            AppearancePreset.entries.forEachIndexed { index, preset ->
                if (index > 0) KoDivider()
                KoRow(
                    title = preset.label,
                    supporting = preset.summary + if (preset == current) " (current)" else "",
                    trailing = {
                        if (preset != current) KoButton(onClick = { onApplyPreset(preset) }, label = "Apply")
                    },
                )
            }
            appearance.savedPresets.forEach { saved ->
                KoDivider()
                KoRow(
                    title = saved.name,
                    supporting = if (saved == appearance.matchingSaved()) "Saved (current)" else "Saved",
                    trailing = {
                        Row {
                            if (saved != appearance.matchingSaved()) {
                                KoButton(onClick = { onApplySavedPreset(saved) }, label = "Apply")
                                Spacer(Modifier.width(KoSpacing.S))
                            }
                            KoButton(onClick = { onDeleteSavedPreset(saved.id) }, label = "Delete", variant = KoButtonVariant.Text)
                        }
                    },
                )
            }
            KoDivider()
            KoRow(
                title = "Save current look",
                supporting = "Keep the Paper, Ink, Card fill, corners, borders, shadow and Accent you have now under a name.",
                trailing = { KoButton(onClick = { savingLook = true }, label = "Save") },
            )
            KoDivider()
            KoRow(
                title = current?.label ?: appearance.matchingSaved()?.name ?: "Custom",
                supporting = "Presets set Paper, Ink, Card fill, corners, borders and Accent. Each stays editable below.",
                trailing = {
                    if (canUndoPreset) KoButton(onClick = onUndoPreset, label = "Undo", variant = KoButtonVariant.Text)
                },
            )
        }

        KoSection("E-ink Preset") {
            KoRow(
                title = "E-ink preset",
                supporting = "Reduced animations, a solid background, the Light theme and bold text. " +
                    "Each stays editable below.",
                trailing = { KoButton(onClick = onApplyEinkPreset, label = "Apply") },
            )
        }

        KoSection("Theme") {
            ChoiceRows(
                options = ThemeMode.entries,
                selected = appearance.theme,
                label = {
                    when (it) {
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                        ThemeMode.FOLLOW_SYSTEM -> "Follow system"
                    }
                },
                onSelect = onThemeSelected,
            )
        }

        PaperInkSection(appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)

        accentSection()

        DesignTokensSection(appearance, onCornerRadiusStep, onBorderWidthStep, onShadowStep, onTextSizeStep, onResetDesignTokens, shadowActions = shadowActions)

        KoSection("Background") {
            KoRow(
                title = "Background image",
                supporting = if (appearance.backgroundImage != null) "Set" else "None",
                trailing = {
                    Row {
                        KoButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, label = "Choose")
                        if (appearance.backgroundImage != null) {
                            Spacer(Modifier.width(KoSpacing.S))
                            KoButton(onClick = onRemoveBackgroundImage, label = "Remove", variant = KoButtonVariant.Text)
                        }
                    }
                },
            )
            if (imageRejected) {
                KoDivider()
                KoRow(title = "That file isn't a picture that can be read.")
            }
            KoDivider()
            StepperRow(
                title = "Home background",
                value = "${appearance.homeBackgroundOpacity}%",
                description = opacityDescription(appearance.homeBackgroundOpacity),
                canDecrease = appearance.homeBackgroundOpacity > AppearanceSettings.MIN_OPACITY,
                canIncrease = appearance.homeBackgroundOpacity < AppearanceSettings.MAX_OPACITY,
                onStep = onHomeBackgroundOpacityStep,
            )
        }
        SettingsNote("Settings, Stats and Vocabulary always have a solid background.")

        KoSection("Font and Text") {
            KoRow(
                title = "Font",
                supporting = appearance.customFontName ?: "System font",
                trailing = {
                    Row {
                        KoButton(onClick = { fontPicker.launch(FONT_MIME_TYPES) }, label = "Choose")
                        if (appearance.customFontName != null) {
                            Spacer(Modifier.width(KoSpacing.S))
                            KoButton(onClick = onResetFont, label = "Reset", variant = KoButtonVariant.Text)
                        }
                    }
                },
            )
            if (fontRejected) {
                KoDivider()
                KoRow(title = "That file isn't a .ttf or .otf font that can be read.")
            }
            KoDivider()
            KoSwitchRow(title = "Bold text", checked = appearance.boldText, onCheckedChange = onBoldTextChange)
            KoDivider()
            StepperRow(
                title = "Text size",
                value = "${(appearance.textScale * 100).roundToInt()}%",
                description = null,
                canDecrease = appearance.textScale > AppearanceSettings.MIN_TEXT_SCALE,
                canIncrease = appearance.textScale < AppearanceSettings.MAX_TEXT_SCALE,
                onStep = onTextScaleStep,
            )
        }
        SettingsNote("Reading widgets keep the system font.")

        KoSection("Reading Widget Text Size") {
            ChoiceRows(
                options = ReadingTextSize.entries,
                selected = appearance.readingTextSize,
                label = { it.label },
                onSelect = onReadingTextSizeSelected,
            )
        }
        SettingsNote("Sizes the text of the Reading widgets, for larger screens. Medium is the default.")

        KoSection("Animations") {
            KoSwitchRow(
                title = "Reduce animations",
                checked = appearance.reduceAnimations,
                onCheckedChange = onReduceAnimationsChange,
            )
            KoDivider()
            KoSwitchRow(
                title = "Slide between pages",
                checked = appearance.slideBetweenPages,
                onCheckedChange = onSlideBetweenPagesChange,
            )
        }
    }
}

/** A row with a title, an optional [description] and a [KoStepper] showing [value]. */
@Composable
internal fun StepperRow(
    title: String,
    value: String,
    description: String?,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
) {
    KoRow(
        title = title,
        supporting = description,
        trailing = {
            KoStepper(value = value, canDecrease = canDecrease, canIncrease = canIncrease, onStep = onStep)
        },
    )
}

internal fun opacityDescription(percent: Int): String = when (percent) {
    AppearanceSettings.MAX_OPACITY -> "Solid: the wallpaper or image is hidden."
    AppearanceSettings.MIN_OPACITY -> "See-through: the wallpaper or image shows fully."
    else -> "$percent% solid."
}

/** [AppearanceSettingsSection] wired to its ViewModel, for Settings' appearance slot. */
@Composable
fun AppearanceSettingsRoute(modifier: Modifier = Modifier) {
    val viewModel: AppearanceSettingsViewModel = hiltViewModel()
    val appearance by viewModel.appearance.collectAsState()
    val fontRejected by viewModel.fontRejected.collectAsState()
    val imageRejected by viewModel.imageRejected.collectAsState()
    val undoLook by viewModel.undoLook.collectAsState()

    AppearanceSettingsSection(
        appearance = appearance,
        fontRejected = fontRejected,
        onThemeSelected = viewModel::onThemeSelected,
        onHomeBackgroundOpacityStep = viewModel::onHomeBackgroundOpacityStep,
        onFontPicked = viewModel::onFontPicked,
        onResetFont = viewModel::onResetFont,
        onBoldTextChange = viewModel::onBoldTextChange,
        onTextScaleStep = viewModel::onTextScaleStep,
        onReduceAnimationsChange = viewModel::onReduceAnimationsChange,
        onApplyEinkPreset = viewModel::onApplyEinkPreset,
        modifier = modifier,
        onSlideBetweenPagesChange = viewModel::onSlideBetweenPagesChange,
        onReadingTextSizeSelected = viewModel::onReadingTextSizeSelected,
        onPaperChange = viewModel::onPaperChange,
        onInkChange = viewModel::onInkChange,
        onFixContrast = viewModel::onFixContrast,
        onCardFillChange = viewModel::onCardFillChange,
        onFixCardContrast = viewModel::onFixCardContrast,
        onCornerRadiusStep = viewModel::onCornerRadiusStep,
        onBorderWidthStep = viewModel::onBorderWidthStep,
        onTextSizeStep = viewModel::onTextSizeStep,
        onResetDesignTokens = viewModel::onResetDesignTokens,
        imageRejected = imageRejected,
        onBackgroundImagePicked = viewModel::onBackgroundImagePicked,
        onRemoveBackgroundImage = viewModel::onRemoveBackgroundImage,
        accentSection = { AccentSettingsRoute() },
        canUndoPreset = undoLook != null,
        onApplyPreset = viewModel::onApplyPreset,
        onUndoPreset = viewModel::onUndoPreset,
        onApplySavedPreset = viewModel::onApplySavedPreset,
        onSaveCurrentLook = viewModel::onSaveCurrentLook,
        onDeleteSavedPreset = viewModel::onDeleteSavedPreset,
        onShadowStep = viewModel::onShadowStep,
        shadowActions = ShadowStyleActions(
            onOffsetXStep = viewModel::onShadowOffsetXStep,
            onOffsetYStep = viewModel::onShadowOffsetYStep,
            onBlurStep = viewModel::onShadowBlurStep,
            onBlurAuto = viewModel::onShadowBlurAuto,
            onColour = viewModel::onShadowColorPicked,
        ),
    )
}

/**
 * The drawer-only Appearance controls (background, then app alignment across and down), wired to
 * the Appearance ViewModel, as sections for the App drawer page. The vertical alignment is a
 * launcher setting, so the caller passes it in.
 */
@Composable
fun AppDrawerAppearanceRoute(
    verticalAlignment: VerticalAlignment,
    onVerticalAlignmentSelected: (VerticalAlignment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: AppearanceSettingsViewModel = hiltViewModel()
    val appearance by viewModel.appearance.collectAsState()

    SettingsSections(modifier) {
        KoSection("Background") {
            StepperRow(
                title = "App drawer background",
                value = "${appearance.drawerBackgroundOpacity}%",
                description = opacityDescription(appearance.drawerBackgroundOpacity),
                canDecrease = appearance.drawerBackgroundOpacity > AppearanceSettings.MIN_OPACITY,
                canIncrease = appearance.drawerBackgroundOpacity < AppearanceSettings.MAX_OPACITY,
                onStep = viewModel::onDrawerBackgroundOpacityStep,
            )
        }
        Column {
            KoSection("App Horizontal Alignment") {
                ChoiceRows(
                    options = HorizontalAlignment.entries,
                    selected = appearance.labelAlignment,
                    label = {
                        when (it) {
                            HorizontalAlignment.START -> "Left"
                            HorizontalAlignment.CENTER -> "Centre"
                            HorizontalAlignment.END -> "Right"
                        }
                    },
                    onSelect = viewModel::onLabelAlignmentSelected,
                )
            }
            SettingsNote("Also used by the app pickers in Settings and on Pages.")
        }
        KoSection("App Vertical Alignment") {
            ChoiceRows(
                options = VerticalAlignment.entries,
                selected = verticalAlignment,
                label = {
                    when (it) {
                        VerticalAlignment.TOP -> "Top"
                        VerticalAlignment.MIDDLE -> "Middle"
                        VerticalAlignment.BOTTOM -> "Bottom"
                    }
                },
                onSelect = onVerticalAlignmentSelected,
            )
        }
    }
}

@Composable
private fun SaveLookDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save current look") },
        text = { KoTextField(value = name, onValueChange = { name = it.take(24) }, placeholder = "Name") },
        confirmButton = {
            KoButton(onClick = { onSave(name) }, label = "Save", variant = KoButtonVariant.Primary, enabled = name.isNotBlank())
        },
        dismissButton = { KoButton(onClick = onDismiss, label = "Cancel", variant = KoButtonVariant.Text) },
    )
}
