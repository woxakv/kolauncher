package io.github.woxakv.koreaderlauncher.presentation.page

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing

/**
 * The spacing the widget being drawn uses: its own values or the global ones. External is the padding between
 * its content and the edge of its box, Gap the space between its items; the box itself never changes.
 */
internal val LocalContentSpacing = compositionLocalOf { PageSpacing() }

/** [PageSpacing]'s External spacing as padding: the horizontal value at the sides, the vertical one above and below. */
internal fun PageSpacing.externalPadding() =
    PaddingValues(horizontal = externalHorizontalDp.dp, vertical = externalVerticalDp.dp)
