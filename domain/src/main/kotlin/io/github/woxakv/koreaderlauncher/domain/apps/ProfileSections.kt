package io.github.woxakv.koreaderlauncher.domain.apps

/**
 * A run of drawer items from one profile. [profile] is null when the system
 * didn't report that profile (the items still show, just without a pause
 * or lock control).
 */
data class ProfileSection<T>(
    val type: ProfileType,
    val profile: UserProfile?,
    val items: List<T>,
)

/**
 * Splits [items] into personal, work and Private Space sections, in that
 * order, keeping the items' order within each section.
 *
 * A locked Private Space keeps its section, so it can be unlocked, but lists
 * none of its apps. A paused work profile still lists its apps: launching one
 * lets the system offer to resume the profile.
 *
 * With [keepEmpty] (the full list), every reported profile gets a section
 * even with no items; without it (search results) empty sections are dropped.
 */
fun <T> sectionByProfile(
    items: List<T>,
    profiles: List<UserProfile>,
    keepEmpty: Boolean = true,
    profileOf: (T) -> ProfileType,
): List<ProfileSection<T>> {
    val byType = items.groupBy(profileOf)
    return ProfileType.entries.mapNotNull { type ->
        val profile = profiles.firstOrNull { it.type == type }
        val locked = type == ProfileType.PRIVATE && profile?.isPaused == true
        val sectionItems = if (locked) emptyList() else byType[type].orEmpty()
        val show = sectionItems.isNotEmpty() || (keepEmpty && profile != null)
        if (show) ProfileSection(type, profile, sectionItems) else null
    }
}
