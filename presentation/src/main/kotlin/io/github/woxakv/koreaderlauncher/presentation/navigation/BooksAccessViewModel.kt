package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Whether the Books folder is chosen, which is what the Library tab needs. Null until read. */
@HiltViewModel
class BooksAccessViewModel @Inject constructor(
    private val storageAccess: StorageAccessRepository,
) : ViewModel() {

    private val _granted = MutableStateFlow<Boolean?>(null)
    val granted: StateFlow<Boolean?> = _granted.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { _granted.value = storageAccess.hasAccess(StorageTarget.BOOKS) }
    }
}
