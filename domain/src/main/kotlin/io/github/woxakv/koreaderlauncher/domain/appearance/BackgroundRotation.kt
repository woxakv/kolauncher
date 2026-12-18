package io.github.woxakv.koreaderlauncher.domain.appearance

/** How the Rotation picks the next Background picture. */
enum class RotationOrder {
    /** As added, then back to the first. */
    IN_ORDER,

    /** Every picture once before any repeats. */
    RANDOM,
}

/**
 * The Rotation of the Background pictures: after [intervalHours] the launcher moves to the next
 * picture, checked when it comes to the front. The interval is kept while [enabled] is off.
 */
data class BackgroundRotation(
    val enabled: Boolean = false,
    val intervalHours: Double = DEFAULT_HOURS,
    val order: RotationOrder = RotationOrder.IN_ORDER,
    /** When the picture last changed, in epoch milliseconds; 0 before any change. */
    val lastChangeAt: Long = 0,
    /** The pictures already shown in this Random pass, so none repeats before all have been shown. */
    val shown: List<String> = emptyList(),
) {
    companion object {
        const val DEFAULT_HOURS = 24.0
        const val MIN_HOURS = 0.1
        const val MAX_HOURS = 720.0

        fun isValidInterval(hours: Double): Boolean = hours.isFinite() && hours in MIN_HOURS..MAX_HOURS
    }
}
