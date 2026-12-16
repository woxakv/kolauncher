package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.runtime.Composable
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.presentation.library.AdvancedAppearanceCard
import io.github.woxakv.koreaderlauncher.presentation.library.WidgetFontRow
import io.github.woxakv.koreaderlauncher.presentation.settings.StepperRow

/** A Clock's font and size for the time and, when shown, the date. */
@Composable
internal fun ClockAdvancedAppearance(
    clock: LauncherWidget.Clock,
    onChange: ((LauncherWidget.Clock) -> LauncherWidget.Clock) -> Unit,
) {
    AdvancedAppearanceCard {
        KoDivider()
        WidgetFontRow(stringResource(R.string.time_font), clock.timeFont) { font -> onChange { it.copy(timeFont = font) } }
        KoDivider()
        ScaleRow(stringResource(R.string.time_size), clock.timeScale) { scale -> onChange { it.copy(timeScale = scale) } }
        if (clock.showDate) {
            KoDivider()
            WidgetFontRow(stringResource(R.string.date_font), clock.dateFont) { font -> onChange { it.copy(dateFont = font) } }
            KoDivider()
            ScaleRow(stringResource(R.string.date_size), clock.dateScale) { scale -> onChange { it.copy(dateScale = scale) } }
        }
        val plain = clock.copy(
            timeFont = null,
            dateFont = null,
            timeScale = LauncherWidget.Clock.MAX_SCALE,
            dateScale = LauncherWidget.Clock.MAX_SCALE,
        )
        if (clock != plain) {
            KoDivider()
            KoRow(title = stringResource(R.string.follow_global_again), onClick = { onChange { plain } })
        }
    }
}

@Composable
private fun ScaleRow(title: String, percent: Int, onChange: (Int) -> Unit) {
    StepperRow(
        title = title,
        value = "$percent%",
        description = stringResource(R.string.of_fitting_size),
        canDecrease = percent > LauncherWidget.Clock.MIN_SCALE,
        canIncrease = percent < LauncherWidget.Clock.MAX_SCALE,
        onStep = { onChange(LauncherWidget.Clock.coerceScale(percent + it * LauncherWidget.Clock.SCALE_STEP)) },
    )
}

/** An App List's font and text size for the app names. */
@Composable
internal fun AppListAdvancedAppearance(
    appList: LauncherWidget.AppList,
    onChange: ((LauncherWidget.AppList) -> LauncherWidget.AppList) -> Unit,
) {
    val size = appList.textSize ?: LauncherWidget.AppList.DEFAULT_TEXT_SIZE
    AdvancedAppearanceCard {
        KoDivider()
        WidgetFontRow(stringResource(R.string.app_name_font), appList.font) { font -> onChange { it.copy(font = font) } }
        KoDivider()
        StepperRow(
            title = stringResource(R.string.app_name_size),
            value = "$size sp",
            description = if (appList.textSize == null) stringResource(R.string.widget_usual_size) else null,
            canDecrease = size > WidgetTextOverrides.MIN_SP,
            canIncrease = size < WidgetTextOverrides.MAX_SP,
            onStep = { steps ->
                onChange { it.copy(textSize = (size + steps).coerceIn(WidgetTextOverrides.MIN_SP, WidgetTextOverrides.MAX_SP)) }
            },
        )
        if (appList.font != null || appList.textSize != null) {
            KoDivider()
            KoRow(title = stringResource(R.string.follow_global_again), onClick = { onChange { it.copy(font = null, textSize = null) } })
        }
    }
}
