package io.github.woxakv.koreaderlauncher.presentation.stats

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.max

private const val MIN_LABEL_AREA_HEIGHT_PX = 40f
private const val LABEL_AREA_TEXT_RATIO = 1.8f
private val BOLD_WEIGHT = FontWeight.SemiBold.weight

/** True when [weight] asks for bold but the resolved font has no bold face of its own. */
internal fun needsFakeBold(weight: FontWeight?, typefaceIsBold: Boolean): Boolean =
    weight != null && weight.weight >= BOLD_WEIGHT && !typefaceIsBold

/** Height of the x-axis label strip: 40px, or more when large text would not fit in it. */
internal fun labelAreaHeightPx(textSizePx: Float): Float =
    max(MIN_LABEL_AREA_HEIGHT_PX, textSizePx * LABEL_AREA_TEXT_RATIO)

/** The theme's small label style (font, bold, text size) as a native [Paint] for chart text. */
@Composable
internal fun rememberChartLabelPaint(color: Color): Paint {
    val style = MaterialTheme.typography.labelSmall
    val density = LocalDensity.current
    val resolver = LocalFontFamilyResolver.current
    val resolved: State<Any> = resolver.resolve(
        fontFamily = style.fontFamily ?: FontFamily.Default,
        fontWeight = style.fontWeight ?: FontWeight.Normal,
    )
    val face = resolved.value as? Typeface
    return Paint().apply {
        isAntiAlias = true
        this.color = color.toArgb()
        typeface = face
        isFakeBoldText = needsFakeBold(style.fontWeight, face?.isBold ?: false)
        textSize = with(density) { style.fontSize.toPx() }
    }
}
