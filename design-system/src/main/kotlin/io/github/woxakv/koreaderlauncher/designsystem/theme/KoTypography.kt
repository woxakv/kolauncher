package io.github.woxakv.koreaderlauncher.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The type roles. Each maps to one Material style; nothing readable is below 14sp. */
enum class KoTextRole { ScreenTitle, SectionHeader, Body, Supporting, Caption, Quote }

/**
 * The size in sp of each [KoTextRole]. The defaults are the Hairline look; the user can change them
 * (Design tokens). Line height is the size plus 6sp, which gives the default 34, 26, 24, 22 and 20.
 */
data class KoTextSizes(
    val screenTitle: Int = 28,
    val sectionHeader: Int = 20,
    val body: Int = 18,
    val supporting: Int = 16,
    val caption: Int = 14,
    val quote: Int = 28,
)

/** The Material style a [role] is drawn with. */
fun Typography.styleFor(role: KoTextRole): TextStyle = when (role) {
    KoTextRole.ScreenTitle -> headlineMedium
    KoTextRole.SectionHeader -> titleMedium
    KoTextRole.Body -> bodyLarge
    KoTextRole.Supporting -> bodyMedium
    KoTextRole.Caption -> bodySmall
    // No Material component uses headlineLarge, so it carries the Quote role.
    KoTextRole.Quote -> headlineLarge
}

/**
 * Material typography built from the Ko roles, set in [fontFamily] (null keeps the system font)
 * and in bold when [boldText] is on. A role in [roleFonts] has that font instead (null there is the
 * system font). Styles outside the roles are clamped to the 14sp floor.
 */
fun koTypography(
    fontFamily: FontFamily?,
    boldText: Boolean,
    sizes: KoTextSizes = KoTextSizes(),
    roleFonts: Map<KoTextRole, FontFamily?> = emptyMap(),
): Typography {
    fun font(role: KoTextRole?) = if (role != null && role in roleFonts) roleFonts[role] else fontFamily
    fun style(weight: FontWeight, size: Int, lineHeight: Int, role: KoTextRole? = null) = TextStyle(
        fontFamily = font(role),
        fontWeight = if (boldText) FontWeight.Bold else weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
    )

    val defaults = Typography()
    return Typography(
        headlineMedium = style(FontWeight.Bold, sizes.screenTitle, sizes.screenTitle + 6, KoTextRole.ScreenTitle),
        titleLarge = style(FontWeight.Bold, 22, 28, KoTextRole.SectionHeader),
        titleMedium = style(FontWeight.Bold, sizes.sectionHeader, sizes.sectionHeader + 6, KoTextRole.SectionHeader),
        bodyLarge = style(FontWeight.Normal, sizes.body, sizes.body + 6, KoTextRole.Body),
        bodyMedium = style(FontWeight.Normal, sizes.supporting, sizes.supporting + 6, KoTextRole.Supporting),
        bodySmall = style(FontWeight.Normal, sizes.caption, sizes.caption + 6, KoTextRole.Caption),
        headlineLarge = style(FontWeight.Normal, sizes.quote, sizes.quote + 6, KoTextRole.Quote),
        labelLarge = style(FontWeight.Medium, 16, 20),
        labelMedium = style(FontWeight.Medium, 14, 20),
        labelSmall = style(FontWeight.Medium, 14, 20),
        titleSmall = style(FontWeight.Medium, 14, 20),
        // Display and the larger headlines keep Material's sizes, in the chosen font and weight.
        displayLarge = defaults.displayLarge.restyled(fontFamily, boldText),
        displayMedium = defaults.displayMedium.restyled(fontFamily, boldText),
        displaySmall = defaults.displaySmall.restyled(fontFamily, boldText),
        headlineSmall = defaults.headlineSmall.restyled(fontFamily, boldText),
    )
}

private fun TextStyle.restyled(fontFamily: FontFamily?, boldText: Boolean) = copy(
    fontFamily = fontFamily ?: this.fontFamily,
    fontWeight = if (boldText) FontWeight.Bold else fontWeight,
)
