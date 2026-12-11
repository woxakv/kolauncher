package io.github.woxakv.koreaderlauncher.data.local.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "StorageAccessLocalDataSource"

@Singleton
class StorageAccessLocalDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
) {
    private fun keyFor(target: StorageTarget) = stringPreferencesKey("granted_tree_uri_${target.name}")

    suspend fun grantedTreeUriString(target: StorageTarget): String? =
        dataStore.data.first()[keyFor(target)]

    suspend fun persistGrant(target: StorageTarget, treeUriString: String) {
        val uri = Uri.parse(treeUriString)
        // Write access too where the folder picker gave it: receiving a book into Books needs it. A
        // grant that is read-only is kept as it is.
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        dataStore.edit { it[keyFor(target)] = treeUriString }
    }

    fun resolveGrantedRoot(treeUriString: String): DocumentFile? =
        DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))

    suspend fun clearGrant(target: StorageTarget) {
        val treeUriString = grantedTreeUriString(target)
        dataStore.edit { it.remove(keyFor(target)) }
        if (treeUriString != null) {
            // Best-effort: the permission may already be gone (e.g. the user
            // revoked it from Android's own settings), which throws - that's
            // not a reason to fail the revoke, since the datastore key above
            // is already cleared either way.
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(treeUriString),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }.onFailure { error -> Log.w(TAG, "Failed to release URI permission for $target", error) }
        }
    }
}
