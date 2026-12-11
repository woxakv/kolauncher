package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.usecase.HasKoreaderAccessUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Whether the KOReader folder is chosen, for the screens that need it (Stats, Vocabulary). The
 * folder is optional: without it they show a quiet empty state instead of an empty or failed
 * load. Null until read, so a screen is not replaced by the empty state while it is unknown.
 */
@HiltViewModel
class KoreaderAccessViewModel @Inject constructor(
    private val hasKoreaderAccess: HasKoreaderAccessUseCase,
) : ViewModel() {

    private val _granted = MutableStateFlow<Boolean?>(null)
    val granted: StateFlow<Boolean?> = _granted.asStateFlow()

    /** Re-reads the grant, so choosing the folder in Settings shows through on coming back. */
    fun refresh() {
        viewModelScope.launch { _granted.value = hasKoreaderAccess() }
    }
}

/** True only when the grant is known to be missing. */
fun Boolean?.needsKoreaderFolder(): Boolean = this == false
