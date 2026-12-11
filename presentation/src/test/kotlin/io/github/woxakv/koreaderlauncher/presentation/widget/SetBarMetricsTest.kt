package io.github.woxakv.koreaderlauncher.presentation.widget

import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.library.SetBarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetBarMetricsTest {
    @Test
    fun `small is today's bar`() {
        val small = SetBarMetrics.of(SetBarSize.SMALL)

        assertEquals(40.dp, small.height)
        assertEquals(14f, small.labelSp)
        assertEquals(22f, small.arrowSp)
        assertEquals(56.dp, small.arrowWidth)
    }

    @Test
    fun `medium and big scale the bar by 1_4 and 1_8`() {
        val medium = SetBarMetrics.of(SetBarSize.MEDIUM)
        val big = SetBarMetrics.of(SetBarSize.BIG)

        assertEquals(56.dp, medium.height)
        assertEquals(72.dp, big.height)
        assertEquals(14f * 1.4f, medium.labelSp, 0.001f)
        assertEquals(22f * 1.8f, big.arrowSp, 0.001f)
    }

    @Test
    fun `the arrow tap area never shrinks below today's`() {
        SetBarSize.entries.forEach { assertTrue(SetBarMetrics.of(it).arrowWidth >= 56.dp) }
    }
}
