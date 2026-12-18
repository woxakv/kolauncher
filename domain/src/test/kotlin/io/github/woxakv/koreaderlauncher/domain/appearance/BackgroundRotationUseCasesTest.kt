package io.github.woxakv.koreaderlauncher.domain.appearance

import io.github.woxakv.koreaderlauncher.core.time.TimeProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.Instant
import java.time.ZoneId

class BackgroundRotationUseCasesTest {

    private val hour = 3_600_000L
    private val appearance = MutableStateFlow(AppearanceSettings())
    private var nowMillis = 100 * hour
    private val clock = object : TimeProvider {
        override fun now(): Instant = Instant.ofEpochMilli(nowMillis)
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }
    private val settings = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(AppearanceSettingsRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "getAppearance" -> appearance
            "setBackgroundImage" -> Unit.also { appearance.value = appearance.value.copy(backgroundImage = args[0] as String?) }
            "setBackgroundRotation" -> Unit.also { appearance.value = appearance.value.copy(backgroundRotation = args[0] as BackgroundRotation) }
            else -> error("unexpected ${method.name}")
        }
    } as AppearanceSettingsRepository

    private var picks = ArrayDeque<Int>()
    private val rotate = RotateBackgroundImageUseCase(settings, clock) { bound -> picks.removeFirstOrNull()?.coerceAtMost(bound - 1) ?: 0 }
    private val set = SetBackgroundRotationUseCase(settings, clock)

    private fun on(
        vararg pictures: String,
        current: String? = pictures.firstOrNull(),
        hours: Double = 1.0,
        order: RotationOrder = RotationOrder.IN_ORDER,
        lastChangeAt: Long = 100 * hour - 2 * hour,
        shown: List<String> = emptyList(),
        enabled: Boolean = true,
    ) {
        appearance.value = AppearanceSettings(
            backgroundImage = current,
            backgroundImages = pictures.toList(),
            backgroundRotation = BackgroundRotation(enabled, hours, order, lastChangeAt, shown),
        )
    }

    @Test
    fun `once the interval has passed the picture moves to the next and the time is recorded`() = runTest {
        on("a", "b", "c")

        rotate()

        assertEquals("b", appearance.value.backgroundImage)
        assertEquals(nowMillis, appearance.value.backgroundRotation.lastChangeAt)
    }

    @Test
    fun `before the interval has passed nothing changes`() = runTest {
        on("a", "b", lastChangeAt = nowMillis - hour / 2)

        rotate()

        assertEquals("a", appearance.value.backgroundImage)
        assertEquals(nowMillis - hour / 2, appearance.value.backgroundRotation.lastChangeAt)
    }

    @Test
    fun `a half hour interval is thirty minutes`() = runTest {
        on("a", "b", hours = 0.5, lastChangeAt = nowMillis - 31 * 60_000)

        rotate()

        assertEquals("b", appearance.value.backgroundImage)
    }

    @Test
    fun `in order wraps from the last to the first`() = runTest {
        on("a", "b", "c", current = "c")

        rotate()

        assertEquals("a", appearance.value.backgroundImage)
    }

    @Test
    fun `a launcher left closed for days moves one picture on, not several`() = runTest {
        on("a", "b", "c", hours = 1.0, lastChangeAt = nowMillis - 72 * hour)

        rotate()

        assertEquals("b", appearance.value.backgroundImage)
    }

    @Test
    fun `off, or with fewer than two pictures, never changes anything`() = runTest {
        on("a", "b", enabled = false)
        rotate()
        assertEquals("a", appearance.value.backgroundImage)

        on("a")
        rotate()
        assertEquals("a", appearance.value.backgroundImage)
        assertEquals(100 * hour - 2 * hour, appearance.value.backgroundRotation.lastChangeAt)
    }

    @Test
    fun `a last change in the future, from a clock set back, does not block the change`() = runTest {
        on("a", "b", lastChangeAt = nowMillis + 50 * hour)

        rotate()

        assertEquals("b", appearance.value.backgroundImage)
    }

    @Test
    fun `random shows every picture once before any repeats`() = runTest {
        on("a", "b", "c", order = RotationOrder.RANDOM)
        val seen = mutableListOf(appearance.value.backgroundImage!!)

        repeat(2) {
            picks += 0
            nowMillis += 2 * hour
            rotate()
            seen += appearance.value.backgroundImage!!
        }

        assertEquals(setOf("a", "b", "c"), seen.toSet())
        assertEquals(3, seen.size)
    }

    @Test
    fun `random starts a new pass without repeating the picture on screen`() = runTest {
        on("a", "b", current = "b", order = RotationOrder.RANDOM, shown = listOf("a", "b"))

        picks += 0
        rotate()

        assertEquals("a", appearance.value.backgroundImage)
        assertEquals(listOf("b", "a"), appearance.value.backgroundRotation.shown)
    }

    @Test
    fun `turning it on starts the interval from now and turning it off keeps the interval`() = runTest {
        on("a", "b", hours = 6.0, enabled = false, lastChangeAt = 0)

        set.setEnabled(true)
        assertTrue(appearance.value.backgroundRotation.enabled)
        assertEquals(nowMillis, appearance.value.backgroundRotation.lastChangeAt)

        rotate()
        assertEquals("a", appearance.value.backgroundImage)

        set.setEnabled(false)
        assertFalse(appearance.value.backgroundRotation.enabled)
        assertEquals(6.0, appearance.value.backgroundRotation.intervalHours, 0.0)
    }

    @Test
    fun `an interval below 0_1 hours or above 720 is refused`() = runTest {
        on("a", "b", hours = 2.0)

        assertFalse(set.setIntervalHours(0.05))
        assertFalse(set.setIntervalHours(721.0))
        assertFalse(set.setIntervalHours(Double.NaN))
        assertEquals(2.0, appearance.value.backgroundRotation.intervalHours, 0.0)

        assertTrue(set.setIntervalHours(0.1))
        assertTrue(set.setIntervalHours(720.0))
        assertEquals(720.0, appearance.value.backgroundRotation.intervalHours, 0.0)
    }
}
