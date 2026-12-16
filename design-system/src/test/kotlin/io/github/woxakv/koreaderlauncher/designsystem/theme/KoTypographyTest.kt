package io.github.woxakv.koreaderlauncher.designsystem.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KoTypographyTest {

    @Test
    fun `bold text makes every style bold`() {
        val typography = koTypography(fontFamily = null, boldText = true)

        assertEquals(FontWeight.Bold, typography.bodyLarge.fontWeight)
        assertEquals(FontWeight.Bold, typography.labelLarge.fontWeight)
        assertEquals(FontWeight.Bold, typography.headlineSmall.fontWeight)
    }

    @Test
    fun `without bold text the role weights are kept`() {
        val typography = koTypography(fontFamily = null, boldText = false)

        assertEquals(FontWeight.Normal, typography.bodyLarge.fontWeight)
        assertEquals(FontWeight.Medium, typography.labelLarge.fontWeight)
    }

    @Test
    fun `a custom font is used by every style`() {
        val typography = koTypography(fontFamily = FontFamily.Serif, boldText = false)

        assertEquals(FontFamily.Serif, typography.bodyLarge.fontFamily)
        assertEquals(FontFamily.Serif, typography.headlineSmall.fontFamily)
        assertEquals(FontFamily.Serif, typography.labelSmall.fontFamily)
    }

    @Test
    fun `the default role sizes and line heights are the Hairline look`() {
        val t = koTypography(fontFamily = null, boldText = false)
        listOf(
            t.styleFor(KoTextRole.ScreenTitle) to (28 to 34),
            t.styleFor(KoTextRole.SectionHeader) to (20 to 26),
            t.styleFor(KoTextRole.Body) to (18 to 24),
            t.styleFor(KoTextRole.Supporting) to (16 to 22),
            t.styleFor(KoTextRole.Caption) to (14 to 20),
        ).forEach { (style, sizes) ->
            assertEquals(sizes.first.toFloat(), style.fontSize.value, 0f)
            assertEquals(sizes.second.toFloat(), style.lineHeight.value, 0f)
        }
    }

    @Test
    fun `a role size changes only that role`() {
        val t = koTypography(fontFamily = null, boldText = false, sizes = KoTextSizes(body = 24, caption = 15))

        assertEquals(24f, t.styleFor(KoTextRole.Body).fontSize.value, 0f)
        assertEquals(30f, t.styleFor(KoTextRole.Body).lineHeight.value, 0f)
        assertEquals(15f, t.styleFor(KoTextRole.Caption).fontSize.value, 0f)
        assertEquals(28f, t.styleFor(KoTextRole.ScreenTitle).fontSize.value, 0f)
    }

    @Test
    fun `a role with its own font uses it and the others keep the default`() {
        val t = koTypography(
            fontFamily = FontFamily.Serif,
            boldText = false,
            sizes = KoTextSizes(quote = 24),
            roleFonts = mapOf(KoTextRole.Quote to FontFamily.Cursive, KoTextRole.Caption to null),
        )

        assertEquals(FontFamily.Cursive, t.styleFor(KoTextRole.Quote).fontFamily)
        assertEquals(24, t.styleFor(KoTextRole.Quote).fontSize.value.toInt())
        assertNull(t.styleFor(KoTextRole.Caption).fontFamily)
        assertEquals(FontFamily.Serif, t.styleFor(KoTextRole.Body).fontFamily)
    }
}
