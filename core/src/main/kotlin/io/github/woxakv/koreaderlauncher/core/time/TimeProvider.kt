package io.github.woxakv.koreaderlauncher.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The current time and the user's time zone. Inject this instead of reading the system clock, so
 * logic that depends on "now" or "today" can be tested with a fixed time.
 */
interface TimeProvider {
    fun now(): Instant
    fun zone(): ZoneId
}

/** Today's date in the user's time zone. */
fun TimeProvider.today(): LocalDate = now().atZone(zone()).toLocalDate()

/** The instant today began: local midnight in the user's time zone. */
fun TimeProvider.startOfToday(): Instant = today().atStartOfDay(zone()).toInstant()

/** The device's clock and its current default time zone (read on every call, so zone changes apply). */
object SystemTimeProvider : TimeProvider {
    override fun now(): Instant = Instant.now()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}
