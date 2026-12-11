package io.github.woxakv.koreaderlauncher.presentation.settings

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
import io.github.woxakv.koreaderlauncher.presentation.page.LauncherWidgetKind

/** Settings for the Page: the grid cell size, side margins, and adding Launcher widgets. */
@Composable
fun PageSettingsSection(
    cellSizeDp: Int,
    onCellSizeStep: (steps: Int) -> Unit,
    pageMarginDp: Int,
    onPageMarginStep: (steps: Int) -> Unit,
    onAddLauncherWidget: (LauncherWidgetKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KoSpacing.L)) {
        KoSection("Page") {
            StepperRow(
                title = "Grid cell size",
                value = "$cellSizeDp dp",
                description = "Larger cells mean fewer, bigger cells.",
                canDecrease = cellSizeDp > GridSettings.MIN_CELL_SIZE_DP,
                canIncrease = cellSizeDp < GridSettings.MAX_CELL_SIZE_DP,
                onStep = onCellSizeStep,
            )
            KoDivider()
            StepperRow(
                title = "Side margins",
                value = "$pageMarginDp dp",
                description = "On each side of every Page.",
                canDecrease = pageMarginDp > GridSettings.MIN_PAGE_MARGIN_DP,
                canIncrease = pageMarginDp < GridSettings.MAX_PAGE_MARGIN_DP,
                onStep = onPageMarginStep,
            )
        }
        KoSection("Launcher Widgets") {
            LauncherWidgetKind.entries.forEachIndexed { index, kind ->
                if (index > 0) KoDivider()
                KoRow(
                    title = kind.label,
                    trailing = { KoButton(onClick = { onAddLauncherWidget(kind) }, label = "Add to Page") },
                )
            }
        }
    }
}
