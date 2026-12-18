package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import kotlinx.coroutines.flow.first

/** Changes the Rotation settings. */
class SetBackgroundRotationUseCase(
    private val settings: AppearanceSettingsRepository,
    private val time: TimeProvider,
) {
    /** Turning it on starts the interval from now, so the picture doesn't change the moment it is switched on. */
    suspend fun setEnabled(enabled: Boolean) {
        val rotation = settings.appearance.first().backgroundRotation
        if (rotation.enabled == enabled) return
        settings.setBackgroundRotation(
            if (enabled) rotation.copy(enabled = true, lastChangeAt = time.now().toEpochMilli(), shown = emptyList())
            else rotation.copy(enabled = false),
        )
    }

    /** False, changing nothing, when [hours] is outside 0.1 to 720. */
    suspend fun setIntervalHours(hours: Double): Boolean {
        if (!BackgroundRotation.isValidInterval(hours)) return false
        settings.setBackgroundRotation(settings.appearance.first().backgroundRotation.copy(intervalHours = hours))
        return true
    }

    suspend fun setOrder(order: RotationOrder) {
        settings.setBackgroundRotation(
            settings.appearance.first().backgroundRotation.copy(order = order, shown = emptyList()),
        )
    }
}

/**
 * Called when the launcher comes to the front: if Rotation is on and the interval has passed since the
 * last change, moves to the next Background picture. [pick] returns a number from 0 until its argument,
 * for Random.
 */
class RotateBackgroundImageUseCase(
    private val settings: AppearanceSettingsRepository,
    private val time: TimeProvider,
    private val pick: (Int) -> Int,
) {
    suspend operator fun invoke() {
        val appearance = settings.appearance.first()
        val rotation = appearance.backgroundRotation
        val pictures = appearance.backgroundImages
        if (!rotation.enabled || pictures.size < 2) return
        val now = time.now().toEpochMilli()
        val due = rotation.lastChangeAt + (rotation.intervalHours * MILLIS_PER_HOUR).toLong()
        // A last change in the future means the clock was set back; don't let it block the change for ever.
        if (now < due && now >= rotation.lastChangeAt) return

        val current = appearance.backgroundImage
        val next: String
        var shown = emptyList<String>()
        when (rotation.order) {
            RotationOrder.IN_ORDER -> {
                val at = pictures.indexOf(current)
                next = pictures[(at + 1) % pictures.size]
            }
            RotationOrder.RANDOM -> {
                val seen = (rotation.shown + listOfNotNull(current)).filter { it in pictures }.distinct()
                var candidates = pictures.filter { it !in seen }
                var pass = seen
                if (candidates.isEmpty()) {
                    // Every picture has been shown: a new pass, which doesn't repeat the one on screen.
                    candidates = pictures.filter { it != current }
                    pass = listOfNotNull(current)
                }
                next = candidates[pick(candidates.size)]
                shown = pass + next
            }
        }
        settings.setBackgroundImage(next)
        settings.setBackgroundRotation(rotation.copy(lastChangeAt = now, shown = shown))
    }

    private companion object {
        const val MILLIS_PER_HOUR = 3_600_000.0
    }
}
