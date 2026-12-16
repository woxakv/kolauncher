@file:OptIn(ExperimentalSerializationApi::class)

package io.github.woxakv.koreaderlauncher.data.apps

import io.github.woxakv.koreaderlauncher.domain.backup.AppOverridesRestore
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

/** One app's overrides, keyed by its AppId fields. */
@Serializable
data class StoredAppOverride(
    @ProtoNumber(1) val packageName: String,
    @ProtoNumber(2) val activityName: String,
    @ProtoNumber(3) val userSerial: Long,
    @ProtoNumber(4) val hidden: Boolean = false,
    @ProtoNumber(5) val label: String? = null,
)

/** The whole app_overrides.pb file. */
@Serializable
data class StoredAppOverrides(
    @ProtoNumber(1) val apps: List<StoredAppOverride> = emptyList(),
)

internal object StoredAppOverridesSerializer : Serializer<StoredAppOverrides> {
    override val defaultValue = StoredAppOverrides()

    override suspend fun readFrom(input: InputStream): StoredAppOverrides = try {
        ProtoBuf.decodeFromByteArray(StoredAppOverrides.serializer(), input.readBytes())
    } catch (e: SerializationException) {
        throw CorruptionException("Unreadable app overrides", e)
    }

    override suspend fun writeTo(t: StoredAppOverrides, output: OutputStream) {
        output.write(ProtoBuf.encodeToByteArray(StoredAppOverrides.serializer(), t))
    }
}

/** A DataStore of hidden and renamed apps, in its own file. */
fun appOverridesDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<StoredAppOverrides> =
    DataStoreFactory.create(serializer = StoredAppOverridesSerializer, scope = scope, produceFile = produceFile)

/**
 * Hidden and renamed apps in a dedicated typed DataStore, one record per
 * AppId, so overrides never collide with other settings and each profile's
 * copy of an app is kept apart.
 */
class DataStoreAppOverridesRepository @Inject constructor(
    private val dataStore: DataStore<StoredAppOverrides>,
) : AppOverridesRepository, AppOverridesRestore {

    override suspend fun replaceAll(overrides: AppOverrides) {
        dataStore.updateData {
            StoredAppOverrides(
                (overrides.hidden + overrides.labels.keys).map { app ->
                    StoredAppOverride(app.packageName, app.activityName, app.userSerial, app in overrides.hidden, overrides.labels[app])
                },
            )
        }
    }

    override val overrides: Flow<AppOverrides> = dataStore.data.map { stored ->
        AppOverrides(
            hidden = stored.apps.filter { it.hidden }.map { it.appId }.toSet(),
            labels = stored.apps.mapNotNull { app -> app.label?.let { app.appId to it } }.toMap(),
        )
    }.distinctUntilChanged()

    override suspend fun setHidden(app: AppId, hidden: Boolean) = update(app) { it.copy(hidden = hidden) }

    override suspend fun setLabel(app: AppId, label: String?) = update(app) { it.copy(label = label) }

    private suspend fun update(app: AppId, change: (StoredAppOverride) -> StoredAppOverride) {
        dataStore.updateData { stored ->
            val current = stored.apps.firstOrNull { it.appId == app }
                ?: StoredAppOverride(app.packageName, app.activityName, app.userSerial)
            val changed = change(current)
            val others = stored.apps.filterNot { it.appId == app }
            // Drop records that no longer override anything.
            val keep = changed.hidden || changed.label != null
            stored.copy(apps = if (keep) others + changed else others)
        }
    }

    private val StoredAppOverride.appId get() = AppId(packageName, activityName, userSerial)
}
