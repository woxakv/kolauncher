package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.presentation.language.summary
import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.presentation.library.AdvancedAppearanceCard
import io.github.woxakv.koreaderlauncher.presentation.library.WidgetFontRow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFilterChipRow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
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
 * The Appearance settings: presets, theme, text and background, then colours, design tokens, fonts,
 * Reading widget text size and animations under Advanced settings, closed until asked for.
 */
@Composable
fun AppearanceSettingsSection(
    appearance: AppearanceSettings,
    onThemeSelected: (ThemeMode) -> Unit,
    onHomeBackgroundOpacityStep: (steps: Int) -> Unit,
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
    onRemoveBackgroundImage: (name: String) -> Unit = {},
    onRemoveAllBackgroundImages: () -> Unit = {},
    onSelectBackgroundImage: (name: String) -> Unit = {},
    intervalInvalid: Boolean = false,
    onRotationEnabledChange: (Boolean) -> Unit = {},
    onRotationIntervalTyped: (String) -> Unit = {},
    onRotationOrderChange: (RotationOrder) -> Unit = {},
    accentSection: @Composable () -> Unit = {},
    fontsSection: @Composable () -> Unit = {},
    iconsSection: @Composable () -> Unit = {},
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
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onBackgroundImagePicked(uri.toString())
    }

    if (savingLook) {
        SaveLookDialog(
            onSave = { onSaveCurrentLook(it); savingLook = false },
            onDismiss = { savingLook = false },
        )
    }

    SettingsSections(modifier) {
        SettingsScreenTitle(stringResource(R.string.appearance_title))

        KoSection(stringResource(R.string.presets)) {
            val current = AppearancePreset.matching(appearance)
            AppearancePreset.entries.forEachIndexed { index, preset ->
                if (index > 0) KoDivider()
                KoRow(
                    title = preset.label,
                    supporting = if (preset == current) {
                        stringResource(R.string.preset_current, preset.summary)
                    } else {
                        preset.summary
                    },
                    trailing = {
                        if (preset != current) KoButton(onClick = { onApplyPreset(preset) }, label = stringResource(R.string.apply))
                    },
                )
            }
            appearance.savedPresets.forEach { saved ->
                KoDivider()
                KoRow(
                    title = saved.name,
                    supporting = stringResource(
                        if (saved == appearance.matchingSaved()) R.string.preset_saved_current else R.string.preset_saved,
                    ),
                    trailing = {
                        Row {
                            if (saved != appearance.matchingSaved()) {
                                KoButton(onClick = { onApplySavedPreset(saved) }, label = stringResource(R.string.apply))
                                Spacer(Modifier.width(KoSpacing.S))
                            }
                            KoButton(onClick = { onDeleteSavedPreset(saved.id) }, label = stringResource(R.string.delete), variant = KoButtonVariant.Text)
                        }
                    },
                )
            }
            KoDivider()
            KoRow(
                title = stringResource(R.string.save_current_look),
                supporting = stringResource(R.string.save_current_look_note),
                trailing = { KoButton(onClick = { savingLook = true }, label = stringResource(R.string.save)) },
            )
            KoDivider()
            KoRow(
                title = current?.label ?: appearance.matchingSaved()?.name ?: stringResource(R.string.custom_look),
                supporting = stringResource(R.string.presets_note),
                trailing = {
                    if (canUndoPreset) KoButton(onClick = onUndoPreset, label = stringResource(R.string.undo), variant = KoButtonVariant.Text)
                },
            )
        }

        KoSection(stringResource(R.string.eink_preset_section)) {
            KoRow(
                title = stringResource(R.string.eink_preset),
                supporting = stringResource(R.string.eink_preset_note),
                trailing = { KoButton(onClick = onApplyEinkPreset, label = stringResource(R.string.apply)) },
            )
        }

        KoSection(stringResource(R.string.theme)) {
            ChoiceRows(
                options = ThemeMode.entries,
                selected = appearance.theme,
                label = {
                    when (it) {
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.FOLLOW_SYSTEM -> stringResource(R.string.theme_system)
                    }
                },
                onSelect = onThemeSelected,
            )
        }

        KoSection(stringResource(R.string.text)) {
            KoSwitchRow(title = stringResource(R.string.bold_text), checked = appearance.boldText, onCheckedChange = onBoldTextChange)
            KoDivider()
            StepperRow(
                title = stringResource(R.string.text_size),
                value = stringResource(R.string.percent, (appearance.textScale * 100).roundToInt()),
                description = null,
                canDecrease = appearance.textScale > AppearanceSettings.MIN_TEXT_SCALE,
                canIncrease = appearance.textScale < AppearanceSettings.MAX_TEXT_SCALE,
                onStep = onTextScaleStep,
            )
        }

        KoSection(stringResource(R.string.background)) {
            KoRow(
                title = stringResource(R.string.background_pictures),
                supporting = stringResource(if (appearance.backgroundImages.isEmpty()) R.string.image_none else R.string.image_set),
                trailing = {
                    Row {
                        KoButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, label = stringResource(R.string.add_picture))
                        if (appearance.backgroundImages.size > 1) {
                            Spacer(Modifier.width(KoSpacing.S))
                            KoButton(onClick = onRemoveAllBackgroundImages, label = stringResource(R.string.remove_all_pictures), variant = KoButtonVariant.Text)
                        }
                    }
                },
            )
            appearance.backgroundImages.forEachIndexed { index, name ->
                KoDivider()
                KoRow(
                    title = stringResource(R.string.picture_n, index + 1),
                    supporting = if (name == appearance.backgroundImage) stringResource(R.string.picture_current) else null,
                    onClick = { onSelectBackgroundImage(name) },
                    trailing = {
                        KoButton(onClick = { onRemoveBackgroundImage(name) }, label = stringResource(R.string.remove), variant = KoButtonVariant.Text)
                    },
                )
            }
            if (appearance.backgroundImages.size > 1) {
                KoDivider()
                RotationRows(
                    rotation = appearance.backgroundRotation,
                    intervalInvalid = intervalInvalid,
                    onEnabledChange = onRotationEnabledChange,
                    onIntervalTyped = onRotationIntervalTyped,
                    onOrderChange = onRotationOrderChange,
                )
            }
            if (imageRejected) {
                KoDivider()
                KoRow(title = stringResource(R.string.not_a_picture))
            }
            KoDivider()
            StepperRow(
                title = stringResource(R.string.home_background),
                value = stringResource(R.string.percent, appearance.homeBackgroundOpacity),
                description = opacityDescription(appearance.homeBackgroundOpacity),
                canDecrease = appearance.homeBackgroundOpacity > AppearanceSettings.MIN_OPACITY,
                canIncrease = appearance.homeBackgroundOpacity < AppearanceSettings.MAX_OPACITY,
                onStep = onHomeBackgroundOpacityStep,
            )
        }
        SettingsNote(stringResource(R.string.solid_note))

        KoSection(stringResource(R.string.advanced_settings)) {
            KoRow(
                title = stringResource(R.string.more_appearance),
                supporting = stringResource(R.string.more_appearance_note),
                onClick = { advancedOpen = !advancedOpen },
                trailing = { Text(if (advancedOpen) "▾" else "▸", style = MaterialTheme.typography.styleFor(KoTextRole.Body)) },
            )
        }
        if (advancedOpen) {
            PaperInkSection(appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)

            accentSection()

            DesignTokensSection(appearance, onCornerRadiusStep, onBorderWidthStep, onShadowStep, onTextSizeStep, onResetDesignTokens, shadowActions = shadowActions)

            fontsSection()

            iconsSection()

            KoSection(stringResource(R.string.widget_text_size)) {
                ChoiceRows(
                    options = ReadingTextSize.entries,
                    selected = appearance.readingTextSize,
                    label = { it.label },
                    onSelect = onReadingTextSizeSelected,
                )
            }
            SettingsNote(stringResource(R.string.widget_text_size_note))

            KoSection(stringResource(R.string.animations)) {
                KoSwitchRow(
                    title = stringResource(R.string.reduce_animations),
                    checked = appearance.reduceAnimations,
                    onCheckedChange = onReduceAnimationsChange,
                )
                KoDivider()
                KoSwitchRow(
                    title = stringResource(R.string.slide_between_pages),
                    checked = appearance.slideBetweenPages,
                    onCheckedChange = onSlideBetweenPagesChange,
                )
            }
        }
    }
}

/** The Rotation of the Background pictures: the switch, the interval in hours and In order or Random. */
@Composable
private fun RotationRows(
    rotation: BackgroundRotation,
    intervalInvalid: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onIntervalTyped: (String) -> Unit,
    onOrderChange: (RotationOrder) -> Unit,
) {
    KoSwitchRow(title = stringResource(R.string.rotation_title), checked = rotation.enabled, onCheckedChange = onEnabledChange)
    var text by rememberSaveable { mutableStateOf(formatHours(rotation.intervalHours)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S)) {
        KoTextField(
            value = text,
            onValueChange = {
                text = it
                onIntervalTyped(it)
            },
            label = stringResource(R.string.rotation_hours),
            supportingText = stringResource(R.string.rotation_hours_hint),
            isError = intervalInvalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.S))
        KoFilterChipRow(
            options = listOf(
                RotationOrder.IN_ORDER to stringResource(R.string.rotation_in_order),
                RotationOrder.RANDOM to stringResource(R.string.rotation_random),
            ),
            selected = rotation.order,
            onSelected = onOrderChange,
        )
    }
}

/** 24 rather than 24.0; 0.5 stays 0.5. */
private fun formatHours(hours: Double): String =
    if (hours % 1.0 == 0.0) hours.toInt().toString() else hours.toString()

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

@Composable
internal fun opacityDescription(percent: Int): String = when (percent) {
    AppearanceSettings.MAX_OPACITY -> stringResource(R.string.opacity_solid)
    AppearanceSettings.MIN_OPACITY -> stringResource(R.string.opacity_clear)
    else -> stringResource(R.string.opacity_partial, percent)
}

/** [AppearanceSettingsSection] wired to its ViewModel, for Settings' appearance slot. */
@Composable
fun AppearanceSettingsRoute(modifier: Modifier = Modifier) {
    val viewModel: AppearanceSettingsViewModel = hiltViewModel()
    val appearance by viewModel.appearance.collectAsState()
    val imageRejected by viewModel.imageRejected.collectAsState()
    val undoLook by viewModel.undoLook.collectAsState()

    AppearanceSettingsSection(
        appearance = appearance,
        onThemeSelected = viewModel::onThemeSelected,
        onHomeBackgroundOpacityStep = viewModel::onHomeBackgroundOpacityStep,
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
        onRemoveAllBackgroundImages = viewModel::onRemoveAllBackgroundImages,
        onSelectBackgroundImage = viewModel::onSelectBackgroundImage,
        intervalInvalid = viewModel.intervalInvalid.collectAsStateWithLifecycle().value,
        onRotationEnabledChange = viewModel::onRotationEnabledChange,
        onRotationIntervalTyped = viewModel::onRotationIntervalTyped,
        onRotationOrderChange = viewModel::onRotationOrderChange,
        accentSection = { AccentSettingsRoute() },
        fontsSection = { FontsSection() },
        iconsSection = { IconPackSection() },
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
        KoSection(stringResource(R.string.background)) {
            StepperRow(
                title = stringResource(R.string.app_drawer_background),
                value = stringResource(R.string.percent, appearance.drawerBackgroundOpacity),
                description = opacityDescription(appearance.drawerBackgroundOpacity),
                canDecrease = appearance.drawerBackgroundOpacity > AppearanceSettings.MIN_OPACITY,
                canIncrease = appearance.drawerBackgroundOpacity < AppearanceSettings.MAX_OPACITY,
                onStep = viewModel::onDrawerBackgroundOpacityStep,
            )
        }
        Column {
            KoSection(stringResource(R.string.horizontal_alignment)) {
                ChoiceRows(
                    options = HorizontalAlignment.entries,
                    selected = appearance.labelAlignment,
                    label = {
                        when (it) {
                            HorizontalAlignment.START -> stringResource(R.string.align_left)
                            HorizontalAlignment.CENTER -> stringResource(R.string.align_centre)
                            HorizontalAlignment.END -> stringResource(R.string.align_right)
                        }
                    },
                    onSelect = viewModel::onLabelAlignmentSelected,
                )
            }
            SettingsNote(stringResource(R.string.alignment_note))
        }
        KoSection(stringResource(R.string.vertical_alignment)) {
            ChoiceRows(
                options = VerticalAlignment.entries,
                selected = verticalAlignment,
                label = {
                    when (it) {
                        VerticalAlignment.TOP -> stringResource(R.string.align_top)
                        VerticalAlignment.MIDDLE -> stringResource(R.string.align_middle)
                        VerticalAlignment.BOTTOM -> stringResource(R.string.align_bottom)
                    }
                },
                onSelect = onVerticalAlignmentSelected,
            )
        }
        DrawerAdvancedAppearance(appearance.drawerText, appearance.textSizes.sectionHeader, viewModel::onDrawerTextChanged)
    }
}

/** The app drawer's font and text size for the app names; [usualSize] is what an unset size draws at. */
@Composable
private fun DrawerAdvancedAppearance(text: DrawerText, usualSize: Int, onChange: (DrawerText) -> Unit) {
    val size = text.textSize ?: usualSize
    AdvancedAppearanceCard(scope = stringResource(R.string.for_app_drawer)) {
        KoDivider()
        WidgetFontRow(stringResource(R.string.app_name_font), text.font) { onChange(text.copy(font = it)) }
        KoDivider()
        StepperRow(
            title = stringResource(R.string.app_name_size),
            value = stringResource(R.string.size_sp, size),
            description = if (text.textSize == null) stringResource(R.string.follows_section_header) else null,
            canDecrease = size > WidgetTextOverrides.MIN_SP,
            canIncrease = size < WidgetTextOverrides.MAX_SP,
            onStep = { onChange(text.copy(textSize = (size + it).coerceIn(WidgetTextOverrides.MIN_SP, WidgetTextOverrides.MAX_SP))) },
        )
        if (text != DrawerText()) {
            KoDivider()
            KoRow(title = stringResource(R.string.follow_global_again), onClick = { onChange(DrawerText()) })
        }
    }
}

@Composable
private fun SaveLookDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_current_look)) },
        text = { KoTextField(value = name, onValueChange = { name = it.take(24) }, placeholder = stringResource(R.string.look_name)) },
        confirmButton = {
            KoButton(onClick = { onSave(name) }, label = stringResource(R.string.save), variant = KoButtonVariant.Primary, enabled = name.isNotBlank())
        },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}
