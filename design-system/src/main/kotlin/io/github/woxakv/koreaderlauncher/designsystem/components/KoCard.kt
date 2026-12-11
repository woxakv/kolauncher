package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.koCardFill

/** An outlined card: a Paper fill, a 1dp gray outline and 8dp corners. No elevation, no tint. */
@Composable
fun KoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .clip(shape)
            .background(koCardFill(), shape)
            .koBorder(MaterialTheme.colorScheme.outline, shape),
        content = content,
    )
}
