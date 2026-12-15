package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import kotlinx.coroutines.flow.first

/*
 * One use case per appearance setting. Settings and the E-ink preset both write through these, so
 * each setting stays independently editable afterwards: nothing in the launcher forces a theme or
 * disables animations behind the user's back.
 */

class SetThemeUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = settings.setThemeMode(mode)
}

class SetHomeBackgroundOpacityUseCase(private val settings: AppearanceSettingsRepository) {
    /** 0 shows the wallpaper fully, 100 is solid; clamped to that range. */
    suspend operator fun invoke(percent: Int) = settings.setHomeBackgroundOpacity(percent)
}

class SetDrawerBackgroundOpacityUseCase(private val settings: AppearanceSettingsRepository) {
    /** 0 shows the wallpaper fully, 100 is solid; clamped to that range. */
    suspend operator fun invoke(percent: Int) = settings.setDrawerBackgroundOpacity(percent)
}

/** The −/+ buttons for the Home background opacity. */
class StepHomeBackgroundOpacityUseCase(private val settings: AppearanceSettingsRepository) {
    /** Changes the opacity by [steps] of [AppearanceSettings.OPACITY_STEP] percent, within range. */
    suspend operator fun invoke(steps: Int) {
        val current = settings.appearance.first().homeBackgroundOpacity
        settings.setHomeBackgroundOpacity(current + steps * AppearanceSettings.OPACITY_STEP)
    }
}

/** The −/+ buttons for the App drawer background opacity. */
class StepDrawerBackgroundOpacityUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(steps: Int) {
        val current = settings.appearance.first().drawerBackgroundOpacity
        settings.setDrawerBackgroundOpacity(current + steps * AppearanceSettings.OPACITY_STEP)
    }
}

class SetBoldTextUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = settings.setBoldText(enabled)
}

/** The −/+ buttons for text size. */
class StepTextScaleUseCase(private val settings: AppearanceSettingsRepository) {
    /**
     * Changes the text size by [steps] of [AppearanceSettings.TEXT_SCALE_STEP], clamped to
     * [AppearanceSettings.MIN_TEXT_SCALE]..[AppearanceSettings.MAX_TEXT_SCALE].
     */
    suspend operator fun invoke(steps: Int) {
        val current = settings.appearance.first().textScale
        settings.setTextScale(current + steps * AppearanceSettings.TEXT_SCALE_STEP)
    }
}

class SetAccentModeUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(mode: AccentMode) = settings.setAccentMode(mode)
}

class SetAccentColorUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(color: Int?) = settings.setAccentColor(color)
}

class SetLabelAlignmentUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(alignment: HorizontalAlignment) = settings.setLabelAlignment(alignment)
}

class SetReadingTextSizeUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(size: ReadingTextSize) = settings.setReadingTextSize(size)
}

class SetReduceAnimationsUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = settings.setReduceAnimations(enabled)
}

class SetSlideBetweenPagesUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = settings.setSlideBetweenPages(enabled)
}

class SetTextSizeUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(role: TextRole, sp: Int) = settings.setTextSize(role, sp)
}

class SetCornerRadiusUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dp: Int) = settings.setCornerRadius(dp)
}

class SetBorderWidthUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dp: Int) = settings.setBorderWidth(dp)
}

class SetShadowUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dp: Int) = settings.setShadow(dp)
}

class SetShadowStyleUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(style: ShadowStyle) = settings.setShadowStyle(style)
}

class SetCardFillUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dark: Boolean, color: Int?) = settings.setCardFill(dark, color)
}

class SetPaperUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dark: Boolean, color: Int?) = settings.setPaper(dark, color)
}

class SetInkUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(dark: Boolean, color: Int?) = settings.setInk(dark, color)
}

/** Copies a font file into app storage and switches to it. */
class ImportCustomFontUseCase(
    private val settings: AppearanceSettingsRepository,
    private val fonts: CustomFontStore,
) {
    /** False, leaving the setting unchanged, when the file at [uri] isn't a usable .ttf/.otf. */
    suspend operator fun invoke(uri: String): Boolean {
        val name = fonts.import(uri) ?: return false
        settings.setCustomFontName(name)
        return true
    }
}

/** Back to the system font; the stored copy is deleted. */
class ResetCustomFontUseCase(
    private val settings: AppearanceSettingsRepository,
    private val fonts: CustomFontStore,
) {
    suspend operator fun invoke() {
        settings.setCustomFontName(null)
        fonts.clear()
    }
}

/** Copies a picture into app storage and shows it behind the launcher. */
class ImportBackgroundImageUseCase(
    private val settings: AppearanceSettingsRepository,
    private val images: BackgroundImageStore,
) {
    /**
     * False, changing nothing, when the file at [uri] isn't a picture that can be read. A solid
     * background would hide the new picture, so it is made see-through; any partial opacity the
     * user chose is kept.
     */
    suspend operator fun invoke(uri: String): Boolean {
        val name = images.import(uri) ?: return false
        settings.setBackgroundImage(name)
        val current = settings.appearance.first()
        if (current.homeBackgroundOpacity == AppearanceSettings.MAX_OPACITY) {
            settings.setHomeBackgroundOpacity(AppearanceSettings.MIN_OPACITY)
        }
        if (current.drawerBackgroundOpacity == AppearanceSettings.MAX_OPACITY) {
            settings.setDrawerBackgroundOpacity(AppearanceSettings.MIN_OPACITY)
        }
        return true
    }
}

/** Removes the picture and goes back to a solid background. */
class RemoveBackgroundImageUseCase(
    private val settings: AppearanceSettingsRepository,
    private val images: BackgroundImageStore,
) {
    suspend operator fun invoke() {
        settings.setBackgroundImage(null)
        settings.setHomeBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
        settings.setDrawerBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
        images.clear()
    }
}
