package io.github.woxakv.koreaderlauncher.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KoTokensTest {

    @Test
    fun `the light grays have the decided values`() {
        val light = KoColors.Light
        assertEquals(Color(0xFF000000), light.ink)
        assertEquals(Color(0xFF444444), light.gray700)
        assertEquals(Color(0xFF666666), light.gray500)
        assertEquals(Color(0xFF999999), light.gray300)
        assertEquals(Color(0xFFDDDDDD), light.gray100)
        assertEquals(Color(0xFFFFFFFF), light.paper)
    }

    @Test
    fun `the dark grays mirror the light ones`() {
        val dark = KoColors.Dark
        assertEquals(Color(0xFFFFFFFF), dark.ink)
        assertEquals(Color(0xFFBBBBBB), dark.gray700)
        assertEquals(Color(0xFF999999), dark.gray500)
        assertEquals(Color(0xFF666666), dark.gray300)
        assertEquals(Color(0xFF222222), dark.gray100)
        assertEquals(Color(0xFF000000), dark.paper)
    }

    @Test
    fun `spacing sits on a 4dp grid`() {
        assertEquals(
            listOf(4.dp, 8.dp, 16.dp, 24.dp, 32.dp),
            listOf(KoSpacing.XS, KoSpacing.S, KoSpacing.M, KoSpacing.L, KoSpacing.XL),
        )
    }

    @Test
    fun `corners are 8dp with a 1dp outline`() {
        assertEquals(8.dp, KoShape.CornerRadius)
        assertEquals(1.dp, KoShape.OutlineWidth)
    }

    @Test
    fun `nothing readable is below 14sp in any Material style`() {
        val t = koTypography(fontFamily = null, boldText = false)
        val styles = listOf(
            t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium,
            t.headlineSmall, t.titleLarge, t.titleMedium, t.titleSmall, t.bodyLarge, t.bodyMedium,
            t.bodySmall, t.labelLarge, t.labelMedium, t.labelSmall,
        )
        styles.forEach { assertTrue("${it.fontSize}", it.fontSize.value >= 14f) }
    }

    @Test
    fun `the five roles have the decided sizes and weights`() {
        val t = koTypography(fontFamily = null, boldText = false)
        assertEquals(28f, t.styleFor(KoTextRole.ScreenTitle).fontSize.value)
        assertEquals(20f, t.styleFor(KoTextRole.SectionHeader).fontSize.value)
        assertEquals(FontWeight.Bold, t.styleFor(KoTextRole.SectionHeader).fontWeight)
        assertEquals(18f, t.styleFor(KoTextRole.Body).fontSize.value)
        assertEquals(16f, t.styleFor(KoTextRole.Supporting).fontSize.value)
        assertEquals(14f, t.styleFor(KoTextRole.Caption).fontSize.value)
    }

    @Test
    fun `custom font and bold text apply to every role`() {
        val t = koTypography(fontFamily = FontFamily.Serif, boldText = true)
        KoTextRole.entries.forEach {
            assertEquals(FontFamily.Serif, t.styleFor(it).fontFamily)
            assertEquals(FontWeight.Bold, t.styleFor(it).fontWeight)
        }
    }

    @Test
    fun `grays derived from black on white are exactly the light grays`() {
        assertEquals(KoColors.Light, KoColors.derive(paper = Color(0xFFFFFFFF), ink = Color(0xFF000000)))
    }

    @Test
    fun `grays derived from white on black are exactly the dark grays`() {
        assertEquals(KoColors.Dark, KoColors.derive(paper = Color(0xFF000000), ink = Color(0xFFFFFFFF)))
    }

    @Test
    fun `derived grays step from paper toward ink`() {
        val sepia = KoColors.derive(paper = Color(0xFFF4ECD8), ink = Color(0xFF222222))
        assertEquals(Color(0xFFF4ECD8), sepia.paper)
        assertEquals(Color(0xFF222222), sepia.ink)
        // Lighter grays sit closer to Paper, darker ones closer to Ink.
        assertTrue(sepia.gray100.red > sepia.gray300.red)
        assertTrue(sepia.gray300.red > sepia.gray500.red)
        assertTrue(sepia.gray500.red > sepia.gray700.red)
    }
}
