package io.github.woxakv.koreaderlauncher.presentation

import io.github.woxakv.koreaderlauncher.domain.appearance.ApplyEinkPresetUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetDrawerBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetHomeBackgroundOpacityUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetBoldTextUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetReduceAnimationsUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.SetThemeUseCase
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository

/** The real E-ink preset, writing to [settings]. */
internal fun testApplyEinkPreset(settings: AppearanceSettingsRepository) = ApplyEinkPresetUseCase(
    SetReduceAnimationsUseCase(settings),
    SetHomeBackgroundOpacityUseCase(settings),
    SetDrawerBackgroundOpacityUseCase(settings),
    SetThemeUseCase(settings),
    SetBoldTextUseCase(settings),
)
