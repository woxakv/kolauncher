package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoAccent
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.koBorder
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoAccent
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors

/**
 * The three button roles. Primary is the one main action (at most one per screen or dialog),
 * Secondary an outlined alternative, Text the quiet one (Cancel, links).
 */
enum class KoButtonVariant { Primary, Secondary, Text }

/** What a button draws: [outline] is null when there is no border. */
data class KoButtonStyle(val outline: Color?, val label: Color, val bold: Boolean)

/**
 * The look of a button role (Design Gallery variant B). Primary is an inverted outline: ink
 * outline and a bold ink label on Paper, never a filled block. Secondary has a gray outline.
 * Text has none. Disabled uses the decorative gray300 label, and the outlines fade.
 * With an [accent] an enabled Primary keeps the outline and bold label and the accent colours
 * both. It never fills a button.
 */
fun koButtonStyle(
    variant: KoButtonVariant,
    enabled: Boolean,
    colors: KoColors,
    accent: KoAccent? = null,
): KoButtonStyle = when {
    variant == KoButtonVariant.Primary && enabled && accent != null ->
        KoButtonStyle(outline = accent.color, label = accent.color, bold = true)
    else -> plainButtonStyle(variant, enabled, colors)
}

private fun plainButtonStyle(variant: KoButtonVariant, enabled: Boolean, colors: KoColors): KoButtonStyle = when (variant) {
    KoButtonVariant.Primary -> KoButtonStyle(
        outline = if (enabled) colors.ink else colors.gray300,
        label = if (enabled) colors.ink else colors.gray300,
        bold = true,
    )
    KoButtonVariant.Secondary -> KoButtonStyle(
        outline = if (enabled) colors.gray500 else colors.gray100,
        label = if (enabled) colors.ink else colors.gray300,
        bold = false,
    )
    KoButtonVariant.Text -> KoButtonStyle(
        outline = null,
        label = if (enabled) colors.ink else colors.gray300,
        bold = false,
    )
}

/** The smallest a tappable element may be. */
val KoMinTarget = 48.dp

/** A button with a text [label] in one of three [variant]s: 8dp corners, 1dp outline, 48dp minimum, no ripple. */
@Composable
fun KoButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: KoButtonVariant = KoButtonVariant.Secondary,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = KoSpacing.M),
    maxLines: Int = Int.MAX_VALUE,
) {
    val style = koButtonStyle(variant, enabled, LocalKoColors.current, LocalKoAccent.current)
    KoButtonSurface(onClick, style, enabled, modifier, contentPadding) {
        Text(
            text = label,
            maxLines = maxLines,
            color = style.label,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** A square 48dp button around an icon or glyph drawn by [content] in the role's label colour. */
@Composable
fun KoIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KoButtonVariant = KoButtonVariant.Text,
    enabled: Boolean = true,
    content: @Composable (tint: Color) -> Unit,
) {
    val style = koButtonStyle(variant, enabled, LocalKoColors.current, LocalKoAccent.current)
    KoButtonSurface(onClick, style, enabled, modifier.defaultMinSize(minWidth = KoMinTarget), PaddingValues(0.dp)) {
        content(style.label)
    }
}

@Composable
private fun KoButtonSurface(
    onClick: () -> Unit,
    style: KoButtonStyle,
    enabled: Boolean,
    modifier: Modifier,
    padding: PaddingValues,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(LocalKoShape.current.cornerRadius)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = KoMinTarget)
            .let { if (style.outline != null) it.koBorder(style.outline, shape) else it }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) { content() }
}
