package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * The E-ink preset: reduced animations, a solid background, the Light theme and bold text.
 * An action, not a mode: it writes those four settings once, through the same use cases as
 * Settings, and each stays individually editable afterwards. It leaves Reading-widget refresh
 * alone, so returning home still refreshes them.
 */
class ApplyEinkPresetUseCase(
    private val setReduceAnimations: SetReduceAnimationsUseCase,
    private val setHomeBackgroundOpacity: SetHomeBackgroundOpacityUseCase,
    private val setDrawerBackgroundOpacity: SetDrawerBackgroundOpacityUseCase,
    private val setTheme: SetThemeUseCase,
    private val setBoldText: SetBoldTextUseCase,
) {

    suspend operator fun invoke() {
        setReduceAnimations(true)
        setHomeBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
        setDrawerBackgroundOpacity(AppearanceSettings.MAX_OPACITY)
        setTheme(ThemeMode.LIGHT)
        setBoldText(true)
    }
}
