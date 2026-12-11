package io.github.woxakv.koreaderlauncher.domain.shortcuts

import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import kotlinx.coroutines.flow.Flow

/**
 * One string naming a pinned shortcut. Each field is length-prefixed, so no two different
 * (package, shortcut id, user) triples can produce the same string, whatever characters they hold.
 * A shortcut id is only unique within its package and user: two browsers can both pin
 * "https://example.com".
 */
fun shortcutIdentity(packageName: String, shortcutId: String, user: String): String =
    "shortcut:${packageName.length}:$packageName${shortcutId.length}:$shortcutId${user.length}:$user"

/**
 * Identifies a pinned shortcut: the publishing app's package, the app's own shortcut id and the
 * profile serial (as in AppId). Safe to persist.
 */
data class ShortcutId(
    val packageName: String,
    val shortcutId: String,
    val userSerial: Long,
) {
    /** A single string form, for list keys and the like. */
    val identity: String get() = shortcutIdentity(packageName, shortcutId, userSerial.toString())
}

/** A shortcut another app asked the launcher to pin (a web page, a contact, a document). */
data class PinnedShortcut(
    val id: ShortcutId,
    val label: String,
    val profile: ProfileType = ProfileType.PERSONAL,
)

/** The shortcuts pinned to this launcher. Readable only while it is the default home app. */
interface PinnedShortcutsRepository {
    /** Emits the current list, then again whenever a shortcut is pinned, changed or removed. */
    fun pinnedShortcuts(): Flow<List<PinnedShortcut>>

    fun launch(shortcut: ShortcutId)

    fun unpin(shortcut: ShortcutId)
}
