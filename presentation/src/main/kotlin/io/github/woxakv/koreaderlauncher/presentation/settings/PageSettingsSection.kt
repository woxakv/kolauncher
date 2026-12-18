package io.github.woxakv.koreaderlauncher.presentation.settings

import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.page.GridSettings
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.presentation.page.LauncherWidgetKind

/** Settings for the Page: the grid cell size, External and Gap spacing, and adding Launcher widgets. */
@Composable
fun PageSettingsSection(
    cellSizeDp: Int,
    onCellSizeStep: (steps: Int) -> Unit,
    spacing: PageSpacing,
    onExternalSpacingStep: (steps: Int) -> Unit,
    onGapSpacingStep: (steps: Int) -> Unit,
    onAddLauncherWidget: (LauncherWidgetKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.L)) {
        KoSection(stringResource(R.string.page)) {
            StepperRow(
                title = stringResource(R.string.grid_cell_size),
                value = "$cellSizeDp dp",
                description = stringResource(R.string.grid_cell_note),
                canDecrease = cellSizeDp > GridSettings.MIN_CELL_SIZE_DP,
                canIncrease = cellSizeDp < GridSettings.MAX_CELL_SIZE_DP,
                onStep = onCellSizeStep,
            )
            KoDivider()
            StepperRow(
                title = stringResource(R.string.external_spacing),
                value = "${spacing.externalHorizontalDp} dp",
                description = stringResource(R.string.external_spacing_note),
                canDecrease = spacing.externalHorizontalDp > PageSpacing.MIN_DP,
                canIncrease = spacing.externalHorizontalDp < PageSpacing.MAX_DP,
                onStep = onExternalSpacingStep,
            )
            KoDivider()
            StepperRow(
                title = stringResource(R.string.gap_spacing),
                value = "${spacing.gapDp} dp",
                description = stringResource(R.string.gap_spacing_note),
                canDecrease = spacing.gapDp > PageSpacing.MIN_DP,
                canIncrease = spacing.gapDp < PageSpacing.MAX_DP,
                onStep = onGapSpacingStep,
            )
        }
        KoSection(stringResource(R.string.launcher_widgets)) {
            LauncherWidgetKind.entries.forEachIndexed { index, kind ->
                if (index > 0) KoDivider()
                KoRow(
                    title = stringResource(kind.label),
                    trailing = { KoButton(onClick = { onAddLauncherWidget(kind) }, label = stringResource(R.string.add_to_page)) },
                )
            }
        }
    }
}
