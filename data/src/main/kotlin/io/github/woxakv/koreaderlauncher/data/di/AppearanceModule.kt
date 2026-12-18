package io.github.woxakv.koreaderlauncher.data.di

import io.github.woxakv.koreaderlauncher.domain.appearance.SetDrawerTextUseCase
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.appearance.FileBackgroundImageStore
import io.github.woxakv.koreaderlauncher.data.appearance.FileCustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundImageStore
import io.github.woxakv.koreaderlauncher.domain.appearance.ImportBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveAllBackgroundImagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RemoveBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RotateBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SelectBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBackgroundRotationUseCase
import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import kotlin.random.Random
import io.github.woxakv.koreaderlauncher.data.eink.AndroidDeviceInfoProvider
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyAppearanceLookUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DeleteSavedPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SaveCurrentLookUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowStyleUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetShadowUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyEinkPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.SetRoleFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDefaultFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.DeleteFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.RenameFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AttachFontFileUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AddFontUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDrawerBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetHomeBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentColorUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetAccentModeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBoldTextUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetLabelAlignmentUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBorderWidthUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCardFillUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetCornerRadiusUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetInkUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetPaperUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReduceAnimationsUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetTextSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReadingTextSizeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetSlideBetweenPagesUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepDrawerBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepHomeBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.StepTextScaleUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetThemeUseCase
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfoProvider
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import kotlinx.coroutines.Dispatchers
import java.util.UUID
import javax.inject.Singleton

/** Appearance settings, the Custom fonts, and the E-ink preset with its device detection. */
@Module
@InstallIn(SingletonComponent::class)
object AppearanceModule {

    @Provides
    fun provideSetDrawerTextUseCase(settings: AppearanceSettingsRepository) = SetDrawerTextUseCase(settings)

    @Provides
    @Singleton
    fun provideCustomFontStore(@ApplicationContext context: Context): CustomFontStore =
        FileCustomFontStore(
            contentResolver = context.contentResolver,
            directory = context.filesDir,
            isLoadableFont = FileCustomFontStore::isLoadableFont,
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    @Singleton
    fun provideBackgroundImageStore(@ApplicationContext context: Context): BackgroundImageStore =
        FileBackgroundImageStore(
            contentResolver = context.contentResolver,
            directory = context.filesDir,
            isReadableImage = FileBackgroundImageStore::isReadableImage,
            names = { UUID.randomUUID().toString() },
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    fun provideImportBackgroundImageUseCase(settings: AppearanceSettingsRepository, images: BackgroundImageStore) =
        ImportBackgroundImageUseCase(settings, images)

    @Provides
    fun provideSetBackgroundRotationUseCase(settings: AppearanceSettingsRepository, time: TimeProvider) =
        SetBackgroundRotationUseCase(settings, time)

    @Provides
    fun provideRotateBackgroundImageUseCase(settings: AppearanceSettingsRepository, time: TimeProvider) =
        RotateBackgroundImageUseCase(settings, time) { bound -> Random.nextInt(bound) }

    @Provides
    fun provideSelectBackgroundImageUseCase(settings: AppearanceSettingsRepository) =
        SelectBackgroundImageUseCase(settings)

    @Provides
    fun provideRemoveAllBackgroundImagesUseCase(settings: AppearanceSettingsRepository, images: BackgroundImageStore) =
        RemoveAllBackgroundImagesUseCase(settings, images)

    @Provides
    fun provideRemoveBackgroundImageUseCase(settings: AppearanceSettingsRepository, images: BackgroundImageStore) =
        RemoveBackgroundImageUseCase(settings, images)

    @Provides
    fun provideSetThemeUseCase(settings: AppearanceSettingsRepository) = SetThemeUseCase(settings)

    @Provides
    fun provideSetHomeBackgroundOpacityUseCase(settings: AppearanceSettingsRepository) = SetHomeBackgroundOpacityUseCase(settings)

    @Provides
    fun provideSetDrawerBackgroundOpacityUseCase(settings: AppearanceSettingsRepository) = SetDrawerBackgroundOpacityUseCase(settings)

    @Provides
    fun provideSetBoldTextUseCase(settings: AppearanceSettingsRepository) = SetBoldTextUseCase(settings)

    @Provides
    fun provideStepHomeBackgroundOpacityUseCase(settings: AppearanceSettingsRepository) = StepHomeBackgroundOpacityUseCase(settings)

    @Provides
    fun provideStepDrawerBackgroundOpacityUseCase(settings: AppearanceSettingsRepository) = StepDrawerBackgroundOpacityUseCase(settings)

    @Provides
    fun provideStepTextScaleUseCase(settings: AppearanceSettingsRepository) = StepTextScaleUseCase(settings)

    @Provides
    fun provideSetLabelAlignmentUseCase(settings: AppearanceSettingsRepository) = SetLabelAlignmentUseCase(settings)

    @Provides
    fun provideSetAccentModeUseCase(settings: AppearanceSettingsRepository) = SetAccentModeUseCase(settings)

    @Provides
    fun provideSetAccentColorUseCase(settings: AppearanceSettingsRepository) = SetAccentColorUseCase(settings)

    @Provides
    fun provideSetReduceAnimationsUseCase(settings: AppearanceSettingsRepository) = SetReduceAnimationsUseCase(settings)

    @Provides
    fun provideSetTextSizeUseCase(settings: AppearanceSettingsRepository) = SetTextSizeUseCase(settings)

    @Provides
    fun provideSetCornerRadiusUseCase(settings: AppearanceSettingsRepository) = SetCornerRadiusUseCase(settings)

    @Provides
    fun provideSetBorderWidthUseCase(settings: AppearanceSettingsRepository) = SetBorderWidthUseCase(settings)

    @Provides
    fun provideSetCardFillUseCase(settings: AppearanceSettingsRepository) = SetCardFillUseCase(settings)

    @Provides
    fun provideSetPaperUseCase(settings: AppearanceSettingsRepository) = SetPaperUseCase(settings)

    @Provides
    fun provideSetInkUseCase(settings: AppearanceSettingsRepository) = SetInkUseCase(settings)

    @Provides
    fun provideSetReadingTextSizeUseCase(settings: AppearanceSettingsRepository) = SetReadingTextSizeUseCase(settings)

    @Provides
    fun provideSetSlideBetweenPagesUseCase(settings: AppearanceSettingsRepository) = SetSlideBetweenPagesUseCase(settings)

    @Provides
    fun provideAddFontUseCase(settings: AppearanceSettingsRepository, fonts: CustomFontStore) =
        AddFontUseCase(settings, fonts) { UUID.randomUUID().toString() }

    @Provides
    fun provideAttachFontFileUseCase(settings: AppearanceSettingsRepository, fonts: CustomFontStore) =
        AttachFontFileUseCase(settings, fonts)

    @Provides
    fun provideRenameFontUseCase(settings: AppearanceSettingsRepository) = RenameFontUseCase(settings)

    @Provides
    fun provideDeleteFontUseCase(settings: AppearanceSettingsRepository, fonts: CustomFontStore) =
        DeleteFontUseCase(settings, fonts)

    @Provides
    fun provideSetDefaultFontUseCase(settings: AppearanceSettingsRepository) = SetDefaultFontUseCase(settings)

    @Provides
    fun provideSetRoleFontUseCase(settings: AppearanceSettingsRepository) = SetRoleFontUseCase(settings)

    @Provides
    fun provideDeviceInfoProvider(@ApplicationContext context: Context): DeviceInfoProvider =
        AndroidDeviceInfoProvider(context)

    @Provides
    fun provideApplyEinkPresetUseCase(
        setReduceAnimations: SetReduceAnimationsUseCase,
        setHomeBackgroundOpacity: SetHomeBackgroundOpacityUseCase,
        setDrawerBackgroundOpacity: SetDrawerBackgroundOpacityUseCase,
        setTheme: SetThemeUseCase,
        setBoldText: SetBoldTextUseCase,
    ) = ApplyEinkPresetUseCase(
        setReduceAnimations,
        setHomeBackgroundOpacity,
        setDrawerBackgroundOpacity,
        setTheme,
        setBoldText,
    )

    @Provides
    fun provideSetShadowUseCase(settings: AppearanceSettingsRepository) = SetShadowUseCase(settings)

    @Provides
    fun provideSetShadowStyleUseCase(settings: AppearanceSettingsRepository) = SetShadowStyleUseCase(settings)

    @Provides
    fun provideSaveCurrentLookUseCase(settings: AppearanceSettingsRepository) = SaveCurrentLookUseCase(settings)

    @Provides
    fun provideDeleteSavedPresetUseCase(settings: AppearanceSettingsRepository) = DeleteSavedPresetUseCase(settings)

    @Provides
    fun provideApplyAppearanceLookUseCase(settings: AppearanceSettingsRepository) =
        ApplyAppearanceLookUseCase(settings)
}
