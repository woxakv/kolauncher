package io.github.woxakv.koreaderlauncher.presentation.apps

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoStepper
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.page.OptionsRadioGroup
import io.github.woxakv.koreaderlauncher.presentation.page.SectionGap

/**
 * The choices that make up an [Arrangement], shared by the app drawer's settings and an App List's
 * options: a List or a Grid, then icons (or the Grid's label), Columns for a Grid, and the icon size.
 */
@Composable
internal fun ArrangementOptions(arrangement: Arrangement, onChange: (Arrangement) -> Unit) {
    OptionsRadioGroup(
        title = stringResource(R.string.arrangement),
        options = ArrangementKind.entries,
        selected = arrangement.kind,
        label = { it.label },
        onSelect = { onChange(arrangement.copy(kind = it)) },
    )

    SectionGap()
    if (arrangement.isGrid) {
        OptionsRadioGroup(
            title = stringResource(R.string.app_icons),
            options = listOf(true, false),
            selected = arrangement.gridLabels,
            label = { if (it) stringResource(R.string.label_under_icon) else stringResource(R.string.icons_only) },
            onSelect = { onChange(arrangement.copy(gridLabels = it)) },
        )

        SectionGap()
        KoSection(stringResource(R.string.columns)) {
            KoRow(
                title = stringResource(R.string.columns),
                trailing = {
                    KoStepper(
                        value = "${arrangement.columns}",
                        canDecrease = arrangement.columns > Arrangement.COLUMNS.first,
                        canIncrease = arrangement.columns < Arrangement.COLUMNS.last,
                        onStep = { onChange(arrangement.withColumns(arrangement.columns + it)) },
                    )
                },
            )
        }
    } else {
        OptionsRadioGroup(
            title = stringResource(R.string.app_icons),
            options = IconPosition.entries,
            selected = arrangement.icons,
            label = { it.label },
            onSelect = { onChange(arrangement.copy(icons = it)) },
        )
    }

    if (arrangement.showsIcon) {
        SectionGap()
        OptionsRadioGroup(
            title = stringResource(R.string.icon_size),
            options = IconSize.entries,
            selected = arrangement.iconSize,
            label = { it.label },
            onSelect = { onChange(arrangement.copy(size = it)) },
        )
    }
}
