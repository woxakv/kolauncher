package io.github.woxakv.koreaderlauncher.presentation.widget

import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Spanned
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * What one Reading widget draws each Type role's text in: the Custom font, absent for the system font,
 * and how much its built-in size is scaled. Glance and RemoteViews cannot load a font file, so text
 * with a Custom font is drawn as an image ([WidgetText]); the rest stays ordinary text.
 */
data class WidgetTextLook(
    val typefaces: Map<TextRole, Typeface> = emptyMap(),
    val factors: Map<TextRole, Float> = emptyMap(),
) {
    fun typeface(role: TextRole): Typeface? = typefaces[role]

    fun factor(role: TextRole): Float = factors[role] ?: 1f
}

val LocalWidgetText = staticCompositionLocalOf { WidgetTextLook() }

/** Room kept off the widget's width for the padding around a line of text. */
private val DEFAULT_SIDE_ROOM = 16.dp

/**
 * Text of [role] in a Reading widget. Ordinary Glance [Text] unless the role has a Custom font, then the same text
 * drawn in that font as an image that reads [text] aloud. [maxWidth] is the room the text may take
 * before it wraps; the widget's width less a small margin when not given.
 */
@Composable
internal fun WidgetText(
    text: CharSequence,
    style: TextStyle,
    role: TextRole,
    modifier: GlanceModifier = GlanceModifier,
    maxLines: Int = Int.MAX_VALUE,
    maxWidth: Dp? = null,
) {
    val look = LocalWidgetText.current
    // Glance's Text drops styled spans (the bold word in a sentence), so such text is always drawn.
    val typeface = look.typeface(role) ?: Typeface.DEFAULT.takeIf { text is Spanned && look.typefaces.isNotEmpty() }
    val factor = look.factor(role)
    val fontSize = style.fontSize?.takeIf { it.isSp }?.let { it * factor }
    if (typeface == null) {
        Text(text = text.toString(), style = style.copy(fontSize = fontSize ?: style.fontSize), modifier = modifier, maxLines = maxLines)
        return
    }
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val fontScale = context.resources.configuration.fontScale
    val room = maxWidth ?: (LocalSize.current.width - DEFAULT_SIDE_ROOM)
    val colour = style.color.getColor(context).toArgb()
    val bold = style.fontWeight == FontWeight.Bold
    val align = when (style.textAlign) {
        TextAlign.Center -> Layout.Alignment.ALIGN_CENTER
        TextAlign.End, TextAlign.Right -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }
    val sizePx = fontSize?.let { it.value * density * fontScale } ?: (14f * factor * density * fontScale)
    val widthPx = (room.value * density).roundToInt().coerceAtLeast(8)
    val image = remember(text.toString(), typeface, sizePx, colour, bold, align, widthPx, maxLines) {
        renderFontText(text, typeface, sizePx, colour, bold, align, widthPx, maxLines)
    }
    Image(
        provider = ImageProvider(image),
        contentDescription = text.toString(),
        modifier = modifier.width((image.width / density).dp).height((image.height / density).dp),
    )
}

/**
 * [text] laid out in [typeface], wrapped to [maxWidthPx] and ellipsised past [maxLines], on a
 * transparent bitmap exactly as wide as its longest line.
 */
internal fun renderFontText(
    text: CharSequence,
    typeface: Typeface,
    sizePx: Float,
    colour: Int,
    bold: Boolean,
    align: Layout.Alignment,
    maxWidthPx: Int,
    maxLines: Int,
): Bitmap {
    val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
        textSize = sizePx
        color = colour
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx)
        .setAlignment(align)
        .setMaxLines(maxLines.coerceAtLeast(1))
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
    val widest = (0 until layout.lineCount).maxOfOrNull { ceil(layout.getLineWidth(it)).toInt() } ?: 1
    // Centred and right-aligned lines are placed against the layout's full width, so keep that
    // width unless the text is narrower than it everywhere.
    val width = widest.coerceIn(1, maxWidthPx)
    val bitmap = Bitmap.createBitmap(width, layout.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (align == Layout.Alignment.ALIGN_NORMAL) {
        layout.draw(canvas)
    } else {
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setMaxLines(maxLines.coerceAtLeast(1))
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
            .draw(canvas)
    }
    return bitmap
}
