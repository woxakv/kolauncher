package io.github.woxakv.koreaderlauncher.domain.apps

import kotlinx.coroutines.flow.Flow

/** Which of the user's profiles an app belongs to. */
enum class ProfileType {
    /** The main profile. */
    PERSONAL,

    /** A managed work profile (or any other secondary profile that is not Private Space). */
    WORK,

    /** Private Space (Android 15+). */
    PRIVATE,
}

/**
 * One of the user's profiles. [serial] matches [AppId.userSerial].
 * [isPaused] is the profile's quiet mode: a paused work profile, or a locked
 * Private Space.
 */
data class UserProfile(
    val serial: Long,
    val type: ProfileType,
    val isPaused: Boolean,
)

/**
 * The profiles the launcher can list apps for. Private Space is only
 * reported when the system lets this app see it (Android 15+, default home
 * app, ACCESS_HIDDEN_PROFILES).
 */
interface UserProfilesRepository {
    /** Emits the current profiles, then again whenever one is paused, resumed, added or removed. */
    fun profiles(): Flow<List<UserProfile>>

    /**
     * Asks the system to pause or resume the profile (lock or unlock Private
     * Space). The system may first show its own confirmation or lock screen.
     */
    fun setPaused(profile: UserProfile, paused: Boolean)
}
