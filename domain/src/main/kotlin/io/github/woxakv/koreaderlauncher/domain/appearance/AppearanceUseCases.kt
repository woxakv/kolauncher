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

class SetDrawerTextUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(text: DrawerText) = settings.setDrawerText(text)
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

/** Copies a picture into app storage and adds it to the Background pictures. */
class ImportBackgroundImageUseCase(
    private val settings: AppearanceSettingsRepository,
    private val images: BackgroundImageStore,
) {
    /**
     * False, changing nothing, when the file at [uri] isn't a picture that can be read. A picture added
     * to a solid background becomes the current one, and the solid background is made see-through so it
     * shows; any partial opacity the user chose is kept. Later pictures wait in the list.
     */
    suspend operator fun invoke(uri: String): Boolean {
        val name = images.import(uri) ?: return false
        val current = settings.appearance.first()
        settings.setBackgroundImages(current.backgroundImages + name)
        if (current.backgroundImage == null) settings.setBackgroundImage(name)
        if (current.homeBackgroundOpacity == AppearanceSettings.MAX_OPACITY) {
            settings.setHomeBackgroundOpacity(AppearanceSettings.MIN_OPACITY)
        }
        if (current.drawerBackgroundOpacity == AppearanceSettings.MAX_OPACITY) {
            settings.setDrawerBackgroundOpacity(AppearanceSettings.MIN_OPACITY)
        }
        return true
    }
}

/** Makes the Background picture called [name] the current one; a name not in the list changes nothing. */
class SelectBackgroundImageUseCase(private val settings: AppearanceSettingsRepository) {
    suspend operator fun invoke(name: String) {
        if (name in settings.appearance.first().backgroundImages) settings.setBackgroundImage(name)
    }
}

/**
 * Removes one Background picture. If it was the current one, the next in order takes over (the first
 * after the last); removing the only one goes back to a solid background.
 */
class RemoveBackgroundImageUseCase(
    private val settings: AppearanceSettingsRepository,
    private val images: BackgroundImageStore,
) {
    suspend operator fun invoke(name: String) {
        val current = settings.appearance.first()
        val index = current.backgroundImages.indexOf(name)
        if (index < 0) return
        val rest = current.backgroundImages - name
        settings.setBackgroundImages(rest)
        if (rest.isEmpty()) {
            solidBackground(settings)
        } else if (current.backgroundImage == name) {
            settings.setBackgroundImage(rest[index % rest.size])
        }
        images.delete(name)
    }
}

/** Removes every Background picture and goes back to a solid background. */
class RemoveAllBackgroundImagesUseCase(
    private val settings: AppearanceSettingsRepository,
    private val images: BackgroundImageStore,
) {
    suspend operator fun invoke() {
        settings.setBackgroundImages(emptyList())
        solidBackground(settings)
        images.clear()
    }
}

private suspend fun solidBackground(settings: AppearanceSettingsRepository) {
    settings.setBackgroundImage(null)
    settings.setHomeBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
    settings.setDrawerBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
}
