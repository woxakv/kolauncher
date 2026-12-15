package io.github.woxakv.koreaderlauncher.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ActivityHeatmapSettingsTest {

    @Test
    fun `a widget nobody configured shows six months of pages read`() {
        val settings = ActivityHeatmapSettings()

        assertEquals(ActivityRange.SIX_MONTHS, settings.range)
        assertEquals(ActivityMetric.PAGES_READ, settings.metric)
        assertEquals(182, settings.range.days)
    }

    @Test
    fun `each range is a whole number of weeks`() {
        assertEquals(listOf(4, 13, 26, 52), ActivityRange.entries.map { it.weeks })
        assertEquals(listOf(28, 91, 182, 364), ActivityRange.entries.map { it.days })
        assertEquals(listOf("1 month", "3 months", "6 months", "12 months"), ActivityRange.entries.map { it.label })
    }

    @Test
    fun `the metric picks pages or minutes from a day`() {
        val day = DailyReadingStat(LocalDate.of(2026, 12, 14), pagesRead = 12, minutesRead = 45)

        assertEquals(12, ActivityMetric.PAGES_READ.valueOf(day))
        assertEquals(45, ActivityMetric.TIME_READ.valueOf(day))
        assertEquals(listOf("Pages read", "Time read"), ActivityMetric.entries.map { it.label })
    }
}
