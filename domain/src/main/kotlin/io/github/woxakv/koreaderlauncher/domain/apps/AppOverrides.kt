package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.Flow

/**
 * The user's changes to how apps are listed: which apps are hidden from the
 * drawer, and the labels they renamed. Both are per [AppId], so the personal
 * and work copies of an app are hidden and renamed separately.
 */
data class AppOverrides(
    val hidden: Set<AppId> = emptySet(),
    val labels: Map<AppId, String> = emptyMap(),
)

/** Stores [AppOverrides]. Read them through [AppCatalog], which applies them. */
interface AppOverridesRepository {
    val overrides: Flow<AppOverrides>

    suspend fun setHidden(app: AppId, hidden: Boolean)

    /** Sets the app's label; null restores the app's own label. */
    suspend fun setLabel(app: AppId, label: String?)
}
