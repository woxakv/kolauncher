package io.github.woxakv.koreaderlauncher.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageNames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** The Page layout, on the app's shared DataStore<Preferences>. */
@Singleton
class PageLayoutLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val names: PageNames,
) {
    private val layoutKey = stringPreferencesKey("page_layout")

    val layout: Flow<PageLayout> = dataStore.data
        .map { decode(it[layoutKey]) }
        .distinctUntilChanged()

    /** Read-modify-write inside one DataStore transaction, so concurrent edits don't lose each other. */
    suspend fun update(transform: (PageLayout) -> PageLayout) {
        dataStore.edit { prefs ->
            prefs[layoutKey] = pageLayoutJson.encodeToString(PageLayoutDto.serializer(), transform(decode(prefs[layoutKey])).toDto())
        }
    }

    private fun decode(stored: String?): PageLayout {
        if (stored == null) return PageLayout.firstLaunch(names.home())
        return runCatching { decodePageLayout(stored) }
            .getOrDefault(PageLayout.initial(names.home()))
    }
}
