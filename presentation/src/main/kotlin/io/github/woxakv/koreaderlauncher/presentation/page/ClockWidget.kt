package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalCustomFonts
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * The Clock Launcher widget: the time (and, when [LauncherWidget.Clock.showDate] is on and the item is tall enough for both, the date under it at 40% of its size but never below 11sp), as large as the item's height allows. It redraws once a
 * minute (the system's time tick), when the time or zone changes, and when the Page comes back.
 */
@Composable
fun ClockWidget(clock: LauncherWidget.Clock, boxHeightPx: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // External spacing is padding inside the box, so the text is sized to what is left of its height.
    val spacing = LocalContentSpacing.current
    val padded = modifier.padding(spacing.externalPadding())
    val heightPx = (boxHeightPx - with(LocalDensity.current) { (spacing.externalVerticalDp * 2).dp.roundToPx() }).coerceAtLeast(1)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = System.currentTimeMillis() }

    val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
    val text = remember(now, pattern) { SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now)) }
    val fontSize = with(LocalDensity.current) { (heightPx * CLOCK_TEXT_HEIGHT_RATIO).toSp() }

    val fonts = LocalCustomFonts.current
    val timeFont = fonts.override(TextRole.BODY, clock.timeFont)
    val dateFont = fonts.override(TextRole.BODY, clock.dateFont)
    val timeScale = clock.timeScale / 100f

    val textAlign = clock.alignment.toTextAlign()
    val color = MaterialTheme.colorScheme.onBackground
    val density = LocalDensity.current
    val sizes = if (clock.showDate) {
        clockSizes(heightPx, heightPx * CLOCK_TEXT_HEIGHT_RATIO, with(density) { CLOCK_MIN_DATE_SIZE.toPx() })
    } else {
        null
    }
    if (sizes == null) {
        Text(
            text = text,
            fontFamily = timeFont,
            fontSize = fontSize * timeScale,
            lineHeight = fontSize * timeScale,
            maxLines = 1,
            softWrap = false,
            textAlign = textAlign,
            color = color,
            modifier = padded
                .fillMaxSize()
                .wrapContentHeight(Alignment.CenterVertically),
        )
    } else {
        val datePattern = stringResource(R.string.date_clock)
        val date = remember(now, datePattern) { dateFormatter(datePattern).format(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())) }
        val timeSize = with(density) { (sizes.timePx * timeScale).toSp() }
        val dateSize = with(density) {
            maxOf(sizes.datePx * clock.dateScale / 100f, CLOCK_MIN_DATE_SIZE.toPx()).toSp()
        }
        Column(
            horizontalAlignment = clock.alignment.toHorizontalAlignment(),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(spacing.gapDp.dp),
            modifier = padded
                .fillMaxSize()
                .wrapContentHeight(Alignment.CenterVertically),
        ) {
            Text(text = text, fontFamily = timeFont, fontSize = timeSize, lineHeight = timeSize, maxLines = 1, softWrap = false, textAlign = textAlign, color = color)
            Text(text = date, fontFamily = dateFont, fontSize = dateSize, lineHeight = dateSize, maxLines = 1, softWrap = false, textAlign = textAlign, color = color)
        }
    }
}

private fun dateFormatter(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

/** The date's font size relative to the time's. */
private const val CLOCK_DATE_SIZE_RATIO = 0.4f

/** The smallest the date is drawn; an item too short for it and the time shows the time only. */
private val CLOCK_MIN_DATE_SIZE = 12.sp

/** Font sizes, in pixels, of a Clock showing time and date. */
internal class ClockSizes(val timePx: Float, val datePx: Float)

/**
 * The time and date sizes for an item [heightPx] high, or null when the two lines (never smaller
 * than [minDatePx] for the date) do not fit and only the time should show. [timeOnlyPx] is the
 * time's size without a date; with a date the time shrinks so both take the usual share.
 */
internal fun clockSizes(heightPx: Int, timeOnlyPx: Float, minDatePx: Float): ClockSizes? {
    val time = timeOnlyPx / (1f + CLOCK_DATE_SIZE_RATIO)
    val date = maxOf(time * CLOCK_DATE_SIZE_RATIO, minDatePx)
    return if (time + date <= heightPx) ClockSizes(time, date) else null
}

private fun HorizontalAlignment.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    HorizontalAlignment.START -> Alignment.Start
    HorizontalAlignment.CENTER -> Alignment.CenterHorizontally
    HorizontalAlignment.END -> Alignment.End
}

/** Digits take about this share of the item's height, leaving room for the font's line spacing. */
private const val CLOCK_TEXT_HEIGHT_RATIO = 0.6f

internal fun HorizontalAlignment.toTextAlign(): TextAlign = when (this) {
    HorizontalAlignment.START -> TextAlign.Start
    HorizontalAlignment.CENTER -> TextAlign.Center
    HorizontalAlignment.END -> TextAlign.End
}

/** What a Clock opens when no app has been chosen for it: the system's alarm screen. */
internal fun openSystemAlarms(context: Context) {
    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { Log.w("ClockWidget", "No app handles the alarm screen", it) }
}
