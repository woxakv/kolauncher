package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoShape
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalReduceAnimations

/**
 * The gray outline every floating surface gets (null when the Border width is 0). Without it a white dialog on a white Page has
 * no edge, on e-ink and in Dark alike, because the theme draws no shadows.
 */
@Composable
fun koOutline(): BorderStroke? {
    val width = LocalKoShape.current.outlineWidth
    return if (width <= 0.dp) null else BorderStroke(width, LocalKoColors.current.gray500)
}

/**
 * The launcher dialog: title as a verb phrase, Cancel (a [KoButton] Text) in [dismissButton], the
 * confirm (a [KoButton] Primary named for the action) in [confirmButton]. It is an [AlertDialog] with the [koOutline] that shows up without a window animation when animations are reduced. */
@Composable
fun KoDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val outline = koOutline()
    val shape = RoundedCornerShape(LocalKoShape.current.cornerRadius)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            DialogWindowAnimations()
            confirmButton()
        },
        modifier = if (outline == null) modifier else modifier.border(outline, shape),
        shape = shape,
        dismissButton = dismissButton,
        title = title,
        text = text,
    )
}

/** A [DropdownMenu] with the [koOutline]. */
@Composable
fun KoMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        border = koOutline(),
        content = content,
    )
}

/** One entry of a [KoMenu]. */
@Composable
fun KoMenuItem(text: @Composable () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    DropdownMenuItem(text = text, onClick = onClick, modifier = modifier)
}

/**
 * A [Dialog] that fills the window (pickers that list many rows). It needs no outline, being
 * full-screen, but drops the window animation when animations are reduced.
 */
@Composable
fun KoFullScreenDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogWindowAnimations()
        content()
    }
}

/**
 * Turns the dialog window's platform animation off while [LocalReduceAnimations] is on. Compose's
 * duration scale doesn't reach it. It is set once the window exists, so the exit animation is
 * removed but the very first frame of the enter animation may still play.
 */
@Composable
private fun DialogWindowAnimations() {
    val reduce = LocalReduceAnimations.current
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        if (reduce) window?.setWindowAnimations(0)
    }
}
