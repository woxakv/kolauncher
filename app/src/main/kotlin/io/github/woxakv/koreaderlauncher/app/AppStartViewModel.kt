package io.github.woxakv.koreaderlauncher.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.app.widget.WidgetUpdateScheduler
import io.github.woxakv.koreaderlauncher.domain.onboarding.ShouldShowOnboardingUseCase
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import io.github.woxakv.koreaderlauncher.presentation.navigation.AppDestinations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppStartViewModel @Inject constructor(
    private val shouldShowOnboarding: ShouldShowOnboardingUseCase,
    private val hasKoreaderAccess: HasKoreaderAccessUseCase,
    private val widgetUpdateScheduler: WidgetUpdateScheduler,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            // Onboarding only runs on the first launch. After that a lost KOReader grant is asked
            // for again in Settings and by the Reading widgets, never by sending the user back.
            _startDestination.value = if (shouldShowOnboarding()) {
                AppDestinations.ONBOARDING
            } else {
                AppDestinations.PAGE
            }
            val hasAccess = hasKoreaderAccess()
            // Covers "on app start if access already exists". The periodic
            // job alone isn't reliable on its own - OS battery/Doze
            // throttling (common and aggressive on e-ink devices) can delay
            // it far past 30 minutes - so every app open also forces an
            // immediate refresh rather than waiting on that schedule.
            if (hasAccess) {
                widgetUpdateScheduler.schedulePeriodicRefresh()
                widgetUpdateScheduler.requestImmediateRefresh()
            }
        }
    }
}
