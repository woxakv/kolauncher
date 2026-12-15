package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.koCardFill
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor

/** Sizes shared by the Ko rows. */
object KoRowMetrics {
    /** Smallest height of a row. */
    val MinRowHeight = 56.dp

    /** Smallest tappable size of a control. */
    val MinTarget = 48.dp
}

/**
 * A card holding one group of rows under a bold Section Header: 8dp corners and a 1dp outline.
 * Put [KoRow]s inside and separate them with [KoDivider].
 */
@Composable
fun KoSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalKoColors.current
    val shape = RoundedCornerShape(LocalKoShape.current.cornerRadius)
    val shadow = LocalKoShape.current.shadow
    val drawn = LocalKoShape.current.drawnShadow
    Column(modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader),
            color = colors.ink,
        )
        Spacer(Modifier.height(KoSpacing.S))
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    when {
                        shadow <= 0.dp -> Modifier
                        drawn != null -> Modifier.drawnShadow(drawn, colors.ink, LocalKoShape.current.cornerRadius)
                        else -> Modifier.shadow(shadow, shape)
                    },
                )
                .clip(shape)
                .background(koCardFill())
                .koBorder(colors.gray500, shape),
            content = content,
        )
    }
}

/** A 1dp Gray100 line between rows inside a card. */
@Composable
fun KoDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(KoShape.DividerWidth).background(LocalKoColors.current.gray100))
}
