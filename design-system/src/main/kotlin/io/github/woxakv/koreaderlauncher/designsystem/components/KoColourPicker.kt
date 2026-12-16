package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.designsystem.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoHsv
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.formatHexColour
import io.github.woxakv.koreaderlauncher.designsystem.theme.parseHexColour
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** A named colour offered as a one-tap choice in [KoColourPickerDialog]. [colour] is 0xRRGGBB. */
data class KoSwatch(val name: String, val colour: Int)

/**
 * The launcher's colour picker, in a [KoDialog]: a hue and saturation wheel, a brightness bar, a
 * hex field and [swatches]. [initial] (0xRRGGBB) is shown as the current colour beside the new
 * one. The wheel and bar move their marker as the finger moves, but the new colour, the hex field
 * and the selected swatch change only when the finger lifts, so an e-ink screen redraws them once.
 * [onConfirm] gets the chosen 0xRRGGBB; nothing is saved by cancelling.
 */
@Composable
fun KoColourPickerDialog(
    title: String,
    initial: Int,
    swatches: List<KoSwatch>,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    // What the markers show while a finger is down, and what the rest of the dialog shows once it lifts.
    var live by remember { mutableStateOf(KoHsv.of(initial)) }
    var settled by remember { mutableStateOf(live) }
    var hex by remember { mutableStateOf(formatHexColour(initial)) }

    fun settle(colour: KoHsv) {
        live = colour
        settled = colour
        hex = formatHexColour(colour.toRgb())
    }

    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KoSpacing.M),
            ) {
                ColourWheel(
                    colour = live,
                    onChange = { live = it },
                    onSettled = { settle(it) },
                    modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 240.dp).fillMaxWidth().aspectRatio(1f),
                )
                BrightnessBar(
                    colour = live,
                    onChange = { live = it },
                    onSettled = { settle(it) },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                )
                KoTextField(
                    value = hex,
                    onValueChange = { text ->
                        hex = text
                        parseHexColour(text)?.let { rgb ->
                            val colour = KoHsv.of(rgb)
                            live = colour
                            settled = colour
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.ko_hex_colour),
                    placeholder = "#1565C0",
                    isError = hex.isNotBlank() && parseHexColour(hex) == null,
                    supportingText = if (hex.isNotBlank() && parseHexColour(hex) == null) {
                        stringResource(R.string.ko_hex_colour_error)
                    } else {
                        null
                    },
                )
                if (swatches.isNotEmpty()) {
                    SwatchRow(swatches, selected = settled.toRgb(), onPick = { settle(KoHsv.of(it)) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(KoSpacing.M)) {
                    Preview(stringResource(R.string.ko_colour_current), initial, Modifier.weight(1f))
                    Preview(stringResource(R.string.ko_colour_new), settled.toRgb(), Modifier.weight(1f))
                }
            }
        },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.ko_cancel), variant = KoButtonVariant.Text) },
        confirmButton = {
            KoButton(onClick = { onConfirm(settled.toRgb()) }, label = stringResource(R.string.ko_use_colour), variant = KoButtonVariant.Primary)
        },
    )
}

@Composable
private fun Preview(label: String, rgb: Int, modifier: Modifier = Modifier) {
    val colors = LocalKoColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.XS)) {
        Text(
            "$label ${formatHexColour(rgb)}",
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(Color(0xFF000000.toInt() or rgb), RoundedCornerShape(4.dp))
                .border(BorderStroke(1.dp, colors.gray500), RoundedCornerShape(4.dp)),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchRow(swatches: List<KoSwatch>, selected: Int, onPick: (Int) -> Unit) {
    val colors = LocalKoColors.current
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
        verticalArrangement = Arrangement.spacedBy(KoSpacing.S),
    ) {
        swatches.forEach { swatch ->
            val isSelected = swatch.colour == selected
            Box(
                Modifier
                    .size(48.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(swatch.colour) })
                    .semantics { contentDescription = swatch.name },
                contentAlignment = Alignment.Center,
            ) {
                // The selected one has a thick ink outline and a check, so the choice is not colour alone.
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Color(0xFF000000.toInt() or swatch.colour), CircleShape)
                        .border(
                            BorderStroke(if (isSelected) 3.dp else 1.dp, if (isSelected) colors.ink else colors.gray500),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        val mark = if (KoHsv.of(swatch.colour).value > 0.6f) Color.Black else Color.White
                        Text("✓", style = MaterialTheme.typography.styleFor(KoTextRole.Body), color = mark)
                    }
                }
            }
        }
    }
}

/** Hue around the circle, saturation out from the middle, dimmed by the colour's brightness. */
@Composable
private fun ColourWheel(
    colour: KoHsv,
    onChange: (KoHsv) -> Unit,
    onSettled: (KoHsv) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKoColors.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    val current by rememberUpdatedState(colour)
    val change by rememberUpdatedState(onChange)
    val settle by rememberUpdatedState(onSettled)

    fun at(position: Offset): KoHsv {
        val radius = size.width / 2f
        val dx = position.x - radius
        val dy = position.y - size.height / 2f
        val hue = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat().let { if (it < 0f) it + 360f else it }
        return current.copy(hue = hue, saturation = (hypot(dx, dy) / radius).coerceIn(0f, 1f))
    }

    fun step(hue: Float, saturation: Float): KoHsv = current.copy(
        hue = ((current.hue + hue) % 360f + 360f) % 360f,
        saturation = (current.saturation + saturation).coerceIn(0f, 1f),
    )

    val wheelName = stringResource(R.string.ko_colour_wheel)
    val wheelState = stringResource(R.string.ko_colour_wheel_state, current.hue.roundToInt(), (current.saturation * 100).roundToInt())
    val nextHue = stringResource(R.string.ko_next_hue)
    val previousHue = stringResource(R.string.ko_previous_hue)
    val moreSaturated = stringResource(R.string.ko_more_saturated)
    val lessSaturated = stringResource(R.string.ko_less_saturated)
    Canvas(
        modifier
            .semantics {
                contentDescription = wheelName
                stateDescription = wheelState
                customActions = listOf(
                    CustomAccessibilityAction(nextHue) { settle(step(15f, 0f)); true },
                    CustomAccessibilityAction(previousHue) { settle(step(-15f, 0f)); true },
                    CustomAccessibilityAction(moreSaturated) { settle(step(0f, 0.1f)); true },
                    CustomAccessibilityAction(lessSaturated) { settle(step(0f, -0.1f)); true },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { position -> settle(at(position)) }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { change(at(it)) },
                    onDragEnd = { settle(current) },
                    onDragCancel = { settle(current) },
                ) { pointer, _ -> change(at(pointer.position)) }
            },
    ) {
        size = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
        val radius = this.size.width / 2f
        val centre = Offset(radius, this.size.height / 2f)
        val hues = (0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }
        drawCircle(Brush.sweepGradient(hues, centre), radius, centre)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), centre, radius), radius, centre)
        drawCircle(Color.Black.copy(alpha = 1f - colour.value), radius, centre)
        drawCircle(colors.gray500, radius, centre, style = Stroke(1.dp.toPx()))

        val angle = Math.toRadians(colour.hue.toDouble())
        val marker = Offset(
            centre.x + (cos(angle) * colour.saturation * radius).toFloat(),
            centre.y + (sin(angle) * colour.saturation * radius).toFloat(),
        )
        drawCircle(Color.White, 12.dp.toPx(), marker, style = Stroke(4.dp.toPx()))
        drawCircle(Color.Black, 12.dp.toPx() - 2.dp.toPx(), marker, style = Stroke(1.5f.dp.toPx()))
    }
}

/** Black on the left to the full colour on the right: the colour's brightness. */
@Composable
private fun BrightnessBar(
    colour: KoHsv,
    onChange: (KoHsv) -> Unit,
    onSettled: (KoHsv) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKoColors.current
    var width by remember { mutableStateOf(0) }
    val current by rememberUpdatedState(colour)
    val change by rememberUpdatedState(onChange)
    val settle by rememberUpdatedState(onSettled)

    fun at(x: Float): KoHsv = current.copy(value = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f))

    val brightnessName = stringResource(R.string.ko_brightness)
    val brightnessState = stringResource(R.string.ko_percent_state, (current.value * 100).roundToInt())
    Canvas(
        modifier
            .semantics {
                contentDescription = brightnessName
                stateDescription = brightnessState
                progressBarRangeInfo = ProgressBarRangeInfo(current.value, 0f..1f, steps = 19)
                setProgress { target -> settle(current.copy(value = target.coerceIn(0f, 1f))); true }
            }
            .pointerInput(Unit) { detectTapGestures { settle(at(it.x)) } }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { change(at(it.x)) },
                    onDragEnd = { settle(current) },
                    onDragCancel = { settle(current) },
                ) { pointer, _ -> change(at(pointer.position.x)) }
            },
    ) {
        width = this.size.width.roundToInt()
        val full = Color.hsv(colour.hue, colour.saturation, 1f)
        val corner = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
        drawRoundRect(Brush.horizontalGradient(listOf(Color.Black, full)), size = this.size, cornerRadius = corner)
        drawRoundRect(colors.gray500, size = this.size, cornerRadius = corner, style = Stroke(1.dp.toPx()))
        val x = colour.value * this.size.width
        val thumb = Size(8.dp.toPx(), this.size.height)
        val topLeft = Offset((x - thumb.width / 2f).coerceIn(0f, this.size.width - thumb.width), 0f)
        drawRoundRect(Color.White, topLeft, thumb, androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(4.dp.toPx()))
        drawRoundRect(Color.Black, topLeft, thumb, androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(1.5f.dp.toPx()))
    }
}
