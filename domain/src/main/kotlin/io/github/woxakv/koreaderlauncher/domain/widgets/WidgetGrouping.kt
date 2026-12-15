package io.github.woxakv.koreaderlauncher.domain.widgets

import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile

/** One app's widgets in one profile, as the widget picker shows them. */
data class WidgetGroup(
    val appLabel: String,
    val packageName: String,
    val userSerial: Long,
    val widgets: List<WidgetProviderInfo>,
    /** The profile [userSerial] belongs to; Personal when it is not among the known profiles. */
    val profile: ProfileType = ProfileType.PERSONAL,
) {
    /** Unique among groups and storable in a Bundle, for list keys. */
    val key: String get() = "$packageName/$userSerial"
}

/**
 * [widgets] grouped by app and profile: this app's own ([ownPackage], the Reading widgets) first,
 * then the rest by app label; widgets by label within a group. A non-blank [query] keeps widgets
 * whose label or app label contains it, ignoring case.
 */
fun groupWidgetsByApp(
    widgets: List<WidgetProviderInfo>,
    ownPackage: String,
    query: String = "",
    profiles: List<UserProfile> = emptyList(),
): List<WidgetGroup> {
    val needle = query.trim()
    return widgets
        .filter { needle.isEmpty() || it.label.contains(needle, ignoreCase = true) || it.appLabel.contains(needle, ignoreCase = true) }
        .groupBy { it.provider.packageName to it.provider.userSerial }
        .map { (key, entries) ->
            WidgetGroup(
                appLabel = entries.first().appLabel,
                packageName = key.first,
                userSerial = key.second,
                widgets = entries.sortedBy { it.label.lowercase() },
                profile = profiles.firstOrNull { it.serial == key.second }?.type ?: ProfileType.PERSONAL,
            )
        }
        .sortedWith(
            compareBy<WidgetGroup> { it.packageName != ownPackage }
                .thenBy { it.appLabel.lowercase() }
                .thenBy { it.userSerial },
        )
}
