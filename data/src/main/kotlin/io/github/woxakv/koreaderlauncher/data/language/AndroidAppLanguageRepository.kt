package io.github.woxakv.koreaderlauncher.data.language

import android.content.Context
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

class AndroidAppLanguageRepository(private val context: Context) : AppLanguageRepository {
    private val state = MutableStateFlow(AppLanguage.SYSTEM)

    // Read again on each subscription: Android's own settings can change it.
    override val language: Flow<AppLanguage> = state.onStart { state.value = AppLocale.read(context) }

    override suspend fun set(language: AppLanguage) {
        AppLocale.write(context, language)
        state.value = language
    }
}
