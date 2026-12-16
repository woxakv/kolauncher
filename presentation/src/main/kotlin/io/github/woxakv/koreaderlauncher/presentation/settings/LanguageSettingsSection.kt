package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import io.github.woxakv.koreaderlauncher.presentation.R
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val repository: AppLanguageRepository,
) : ViewModel() {
    val language = repository.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppLanguage.SYSTEM)

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch { repository.set(language) }
    }
}

/** Settings > Language: follow the system, or one of the translations, each named in itself. */
@Composable
fun LanguageSettingsRoute() {
    val viewModel: LanguageViewModel = hiltViewModel()
    val selected by viewModel.language.collectAsState()
    val names = mapOf(
        AppLanguage.SYSTEM to stringResource(R.string.language_system),
        AppLanguage.ENGLISH to stringResource(R.string.language_english),
        AppLanguage.FRENCH to stringResource(R.string.language_french),
        AppLanguage.SPANISH to stringResource(R.string.language_spanish),
        AppLanguage.CHINESE_SIMPLIFIED to stringResource(R.string.language_chinese_simplified),
    )

    SettingsSections {
        SettingsScreenTitle(stringResource(R.string.settings_language))
        KoSection(stringResource(R.string.settings_language)) {
            ChoiceRows(
                options = AppLanguage.entries,
                selected = selected,
                label = { names.getValue(it) },
                onSelect = viewModel::onLanguageSelected,
            )
        }
    }
}
