package io.github.woxakv.koreaderlauncher.designsystem.components

import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.DrawnShadow

/**
 * The card's rounded shape, moved by the shadow's offsets and filled with its colour (or [ink]), under
 * the card. A blur of 0 gives the crisp block of a hard shadow; where the device cannot blur a drawing
 * it is crisp at any blur.
 */
internal fun Modifier.drawnShadow(shadow: DrawnShadow, ink: Color, cornerRadius: Dp): Modifier = drawBehind {
    val blurPx = shadow.blur.toPx()
    val radius = cornerRadius.toPx()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = (shadow.color ?: ink).toArgb()
        if (blurPx > 0f) maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }
    val dx = shadow.offsetX.toPx()
    val dy = shadow.offsetY.toPx()
    drawIntoCanvas {
        it.nativeCanvas.drawRoundRect(dx, dy, dx + size.width, dy + size.height, radius, radius, paint)
    }
}
