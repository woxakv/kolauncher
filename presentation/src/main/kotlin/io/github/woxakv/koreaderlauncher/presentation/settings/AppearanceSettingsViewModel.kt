package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.language.ScreenNames
import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDrawerTextUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyAppearanceLookUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearancePreset
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceLook
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyEinkPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DeleteSavedPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SaveCurrentLookUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SavedPreset
import io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowStyleUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import io.github.woxakv.koreaderlauncher.domain.appearance.look
import io.github.woxakv.koreaderlauncher.domain.appearance.ImportBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveAllBackgroundImagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import io.github.woxakv.koreaderlauncher.domain.appearance.SelectBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBackgroundRotationUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBoldTextUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontWidgetUsage
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.SetRoleFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDefaultFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DeleteFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RenameFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AttachFontFileUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AddFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetLabelAlignmentUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReduceAnimationsUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.PaperInk
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBorderWidthUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCornerRadiusUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCardFillUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetInkUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetTextSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.SetPaperUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReadingTextSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetSlideBetweenPagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetThemeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepDrawerBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepHomeBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepTextScaleUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The Appearance section of Settings. Each control writes one setting. */
@HiltViewModel
class AppearanceSettingsViewModel @Inject constructor(
    private val appearanceSettings: AppearanceSettingsRepository,
    private val setTheme: SetThemeUseCase,
    private val stepHomeBackgroundOpacity: StepHomeBackgroundOpacityUseCase,
    private val stepDrawerBackgroundOpacity: StepDrawerBackgroundOpacityUseCase,
    private val setBoldText: SetBoldTextUseCase,
    private val stepTextScale: StepTextScaleUseCase,
    private val setLabelAlignment: SetLabelAlignmentUseCase,
    private val setDrawerText: SetDrawerTextUseCase,
    private val setReduceAnimations: SetReduceAnimationsUseCase,
    private val setSlideBetweenPages: SetSlideBetweenPagesUseCase,
    private val setReadingTextSize: SetReadingTextSizeUseCase,
    private val setPaper: SetPaperUseCase,
    private val setCornerRadius: SetCornerRadiusUseCase,
    private val setTextSize: SetTextSizeUseCase,
    private val setBorderWidth: SetBorderWidthUseCase,
    private val setInk: SetInkUseCase,
    private val setCardFill: SetCardFillUseCase,
    private val addFont: AddFontUseCase,
    private val attachFontFile: AttachFontFileUseCase,
    private val renameFont: RenameFontUseCase,
    private val deleteFont: DeleteFontUseCase,
    private val setDefaultFont: SetDefaultFontUseCase,
    private val setRoleFont: SetRoleFontUseCase,
    private val fontStore: CustomFontStore,
    private val fontWidgets: FontWidgetUsage,
    private val names: ScreenNames,
    private val applyEinkPreset: ApplyEinkPresetUseCase,
    private val importBackgroundImage: ImportBackgroundImageUseCase,
    private val removeBackgroundImage: RemoveBackgroundImageUseCase,
    private val removeAllBackgroundImages: RemoveAllBackgroundImagesUseCase,
    private val selectBackgroundImage: SelectBackgroundImageUseCase,
    private val setBackgroundRotation: SetBackgroundRotationUseCase,
    private val applyLook: ApplyAppearanceLookUseCase,
    private val setShadow: SetShadowUseCase,
    private val setShadowStyle: SetShadowStyleUseCase,
    private val saveCurrentLook: SaveCurrentLookUseCase,
    private val deleteSavedPreset: DeleteSavedPresetUseCase,
) : ViewModel() {

    val appearance: StateFlow<AppearanceSettings> = appearanceSettings.appearance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppearanceSettings())

    private val _fontRejected = MutableStateFlow(false)

    /** True after the last picked file turned out not to be a usable font. */
    val fontRejected: StateFlow<Boolean> = _fontRejected.asStateFlow()

    private val _imageRejected = MutableStateFlow(false)

    /** True after the last picked file turned out not to be a readable picture. */
    val imageRejected: StateFlow<Boolean> = _imageRejected.asStateFlow()

    /** [uri] is the document the system file picker returned. */
    fun onBackgroundImagePicked(uri: String) {
        viewModelScope.launch { _imageRejected.value = !importBackgroundImage(uri) }
    }

    fun onRemoveBackgroundImage(name: String) {
        _imageRejected.value = false
        viewModelScope.launch { removeBackgroundImage(name) }
    }

    fun onRemoveAllBackgroundImages() {
        _imageRejected.value = false
        viewModelScope.launch { removeAllBackgroundImages() }
    }

    private val _intervalInvalid = MutableStateFlow(false)

    /** True after the last typed Rotation interval was refused (not a number, or outside 0.1 to 720 hours). */
    val intervalInvalid: StateFlow<Boolean> = _intervalInvalid.asStateFlow()

    fun onRotationEnabledChange(enabled: Boolean) {
        viewModelScope.launch { setBackgroundRotation.setEnabled(enabled) }
    }

    fun onRotationOrderChange(order: RotationOrder) {
        viewModelScope.launch { setBackgroundRotation.setOrder(order) }
    }

    /** [text] is what the user typed, in hours; a comma counts as the decimal point. */
    fun onRotationIntervalTyped(text: String) {
        val hours = text.trim().replace(',', '.').toDoubleOrNull()
        viewModelScope.launch { _intervalInvalid.value = hours == null || !setBackgroundRotation.setIntervalHours(hours) }
    }

    fun onSelectBackgroundImage(name: String) {
        viewModelScope.launch { selectBackgroundImage(name) }
    }

    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { setTheme(mode) }
    }

    /** Changes the opacity by [steps] of [AppearanceSettings.OPACITY_STEP] percent. */
    fun onHomeBackgroundOpacityStep(steps: Int) {
        viewModelScope.launch { stepHomeBackgroundOpacity(steps) }
    }

    fun onDrawerBackgroundOpacityStep(steps: Int) {
        viewModelScope.launch { stepDrawerBackgroundOpacity(steps) }
    }

    fun onBoldTextChange(enabled: Boolean) {
        viewModelScope.launch { setBoldText(enabled) }
    }

    /** Changes the text size by [steps] of [AppearanceSettings.TEXT_SCALE_STEP]. */
    fun onTextScaleStep(steps: Int) {
        viewModelScope.launch { stepTextScale(steps) }
    }

    fun onDrawerTextChanged(text: DrawerText) {
        viewModelScope.launch { setDrawerText(text) }
    }

    fun onLabelAlignmentSelected(alignment: HorizontalAlignment) {
        viewModelScope.launch { setLabelAlignment(alignment) }
    }

    fun onReduceAnimationsChange(enabled: Boolean) {
        viewModelScope.launch { setReduceAnimations(enabled) }
    }

    fun onReadingTextSizeSelected(size: ReadingTextSize) {
        viewModelScope.launch { setReadingTextSize(size) }
    }

    fun onSlideBetweenPagesChange(enabled: Boolean) {
        viewModelScope.launch { setSlideBetweenPages(enabled) }
    }

    /** [color] is 0xRRGGBB; null restores the theme's white or black. */
    fun onPaperChange(dark: Boolean, color: Int?) {
        viewModelScope.launch { setPaper(dark, color) }
    }

    fun onInkChange(dark: Boolean, color: Int?) {
        viewModelScope.launch { setInk(dark, color) }
    }

    /** [color] is 0xRRGGBB; null restores Paper. */
    fun onCardFillChange(dark: Boolean, color: Int?) {
        viewModelScope.launch { setCardFill(dark, color) }
    }

    /**
     * Moves the theme's Ink until it reads on its Card fill, then on its Paper. A card and a Paper
     * far apart in lightness have no common Ink, and then the Paper wins.
     */
    fun onFixCardContrast(dark: Boolean) {
        val settings = appearance.value
        val paper = settings.paper(dark) ?: if (dark) 0x000000 else 0xFFFFFF
        val card = settings.cardFill(dark) ?: paper
        val ink = settings.ink(dark) ?: if (dark) 0xFFFFFF else 0x000000
        viewModelScope.launch { setInk(dark, PaperInk.fixInk(paper, PaperInk.fixInk(card, ink))) }
    }

    /** Moves the theme's Ink until it reads on its Paper (see PaperInk.fixInk). */
    fun onFixContrast(dark: Boolean) {
        val settings = appearance.value
        val paper = settings.paper(dark) ?: if (dark) 0x000000 else 0xFFFFFF
        val ink = settings.ink(dark) ?: if (dark) 0xFFFFFF else 0x000000
        viewModelScope.launch { setInk(dark, PaperInk.fixInk(paper, ink)) }
    }

    /** Changes the corner radius by [steps] dp, within its range. */
    fun onCornerRadiusStep(steps: Int) {
        viewModelScope.launch { setCornerRadius(appearanceSettings.appearance.first().cornerRadiusDp + steps) }
    }

    /** Changes the border width by [steps] dp, within its range; 0 draws no outline. */
    fun onBorderWidthStep(steps: Int) {
        viewModelScope.launch { setBorderWidth(appearanceSettings.appearance.first().borderWidthDp + steps) }
    }

    /** Changes the size of [role] by [steps] sp, within 14 to 40. */
    fun onTextSizeStep(role: TextRole, steps: Int) {
        viewModelScope.launch { setTextSize(role, appearanceSettings.appearance.first().textSizes[role] + steps) }
    }

    /** Puts the Design tokens back to the Hairline look: 8dp corners, a 1dp border, the default text sizes. */
    fun onResetDesignTokens() {
        viewModelScope.launch {
            TextRole.entries.forEach { setTextSize(it, it.defaultSp) }
            setCornerRadius(AppearanceSettings.DEFAULT_CORNER_RADIUS)
            setBorderWidth(AppearanceSettings.DEFAULT_BORDER_WIDTH)
            setShadow(AppearanceSettings.DEFAULT_SHADOW)
            setShadowStyle(ShadowStyle())
        }
    }

    private val _undoLook = MutableStateFlow<AppearanceLook?>(null)

    /** The look from before the last preset was applied, while it can still be undone. */
    val undoLook: StateFlow<AppearanceLook?> = _undoLook.asStateFlow()

    fun onApplyPreset(preset: AppearancePreset) = applyLookWithUndo(preset.look)

    fun onApplySavedPreset(preset: SavedPreset) = applyLookWithUndo(preset.look)

    fun onSaveCurrentLook(name: String) {
        viewModelScope.launch { saveCurrentLook(name) }
    }

    fun onDeleteSavedPreset(id: String) {
        viewModelScope.launch { deleteSavedPreset(id) }
    }

    fun onShadowStep(steps: Int) {
        viewModelScope.launch { setShadow(appearanceSettings.appearance.first().shadowDp + steps) }
    }

    /** Moves the shadow [steps] dp right, within 0 to 12. */
    fun onShadowOffsetXStep(steps: Int) = changeShadowStyle { _, style -> style.copy(offsetXDp = style.offsetXDp + steps) }

    /** Moves the shadow [steps] dp down, within 0 to 12. */
    fun onShadowOffsetYStep(steps: Int) = changeShadowStyle { _, style -> style.copy(offsetYDp = style.offsetYDp + steps) }

    /** Changes the blur by [steps] dp, within 0 to 12; from Auto it starts at the shadow size. */
    fun onShadowBlurStep(steps: Int) = changeShadowStyle { size, style -> style.copy(blurDp = style.blurFor(size) + steps) }

    /** Puts the blur back to Auto, which follows the shadow size. */
    fun onShadowBlurAuto() = changeShadowStyle { _, style -> style.copy(blurDp = null) }

    /** Sets the shadow colour (0xRRGGBB); null restores the default. */
    fun onShadowColorPicked(color: Int?) = changeShadowStyle { _, style -> style.copy(color = color) }

    private fun changeShadowStyle(change: (sizeDp: Int, ShadowStyle) -> ShadowStyle) {
        viewModelScope.launch {
            val current = appearanceSettings.appearance.first()
            setShadowStyle(change(current.shadowDp, current.shadowStyle))
        }
    }

    private fun applyLookWithUndo(look: AppearanceLook) {
        viewModelScope.launch {
            val before = appearanceSettings.appearance.first().look()
            if (before == look) return@launch
            _undoLook.value = before
            applyLook(look)
        }
    }

    fun onUndoPreset() {
        val before = _undoLook.value ?: return
        _undoLook.value = null
        viewModelScope.launch { applyLook(before) }
    }

    fun onApplyEinkPreset() {
        viewModelScope.launch { applyEinkPreset() }
    }

    /** The ids of the listed fonts with no file on this device. */
    val missingFonts: StateFlow<Set<String>> = appearanceSettings.appearance
        .map { settings -> settings.fonts.fonts.map { it.id }.filter { fontStore.file(it) == null }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _fontToName = MutableStateFlow<String?>(null)

    /** The id of a font just added, for the user to name. */
    val fontToName: StateFlow<String?> = _fontToName.asStateFlow()

    private val _deleteRequest = MutableStateFlow<DeleteFontRequest?>(null)

    /** The font the user is being asked about deleting. */
    val deleteRequest: StateFlow<DeleteFontRequest?> = _deleteRequest.asStateFlow()

    /** [uri] is the document the system file picker returned. */
    fun onFontPicked(uri: String) {
        viewModelScope.launch {
            val id = addFont(uri)
            _fontRejected.value = id == null
            _fontToName.value = id
        }
    }

    /** A file for a listed font that has none. */
    fun onFontFilePicked(id: String, uri: String) {
        viewModelScope.launch { _fontRejected.value = !attachFontFile(id, uri) }
    }

    fun onRenameFont(id: String, name: String) {
        _fontToName.value = null
        viewModelScope.launch { renameFont(id, name) }
    }

    fun onFontNamed() {
        _fontToName.value = null
    }

    fun onAskDeleteFont(id: String) {
        viewModelScope.launch {
            val settings = appearanceSettings.appearance.first()
            val fonts = settings.fonts
            val font = fonts.fonts.firstOrNull { it.id == id } ?: return@launch
            val ref = FontRef.Added(id)
            val places = listOfNotNull(names.defaultFont().takeIf { fonts.default == ref }) +
                TextRole.entries.filter { fonts.roles[it] == ref }.map(names::textRole) +
                listOfNotNull(names.appDrawer().takeIf { settings.drawerText.font == ref }) +
                fontWidgets.widgetsUsing(id)
            _deleteRequest.value = DeleteFontRequest(id, font.name, places)
        }
    }

    fun onConfirmDeleteFont() {
        val request = _deleteRequest.value ?: return
        _deleteRequest.value = null
        viewModelScope.launch { deleteFont(request.id) }
    }

    fun onCancelDeleteFont() {
        _deleteRequest.value = null
    }

    fun onDefaultFontSelected(font: FontRef) {
        viewModelScope.launch { setDefaultFont(font) }
    }

    /** Null makes [role] follow the Default font. */
    fun onRoleFontSelected(role: TextRole, font: FontRef?) {
        viewModelScope.launch { setRoleFont(role, font) }
    }
}

/** What deleting a font would change: the [places] that use it go back to the Default. */
data class DeleteFontRequest(val id: String, val name: String, val places: List<String>)
