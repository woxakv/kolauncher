package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoColourPickerDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwatch
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.PaperInk

/** Colours offered in the picker for a Paper or an Ink: pale to dark, plus a few tinted papers. */
private val PaperInkSwatches = listOf(
    KoSwatch("White", 0xFFFFFF),
    KoSwatch("Cream", 0xF4ECD8),
    KoSwatch("Light gray", 0xE6E6E6),
    KoSwatch("Sage", 0xDCE5D5),
    KoSwatch("Dark gray", 0x333333),
    KoSwatch("Charcoal", 0x1E1E1E),
    KoSwatch("Navy", 0x0B1F3A),
    KoSwatch("Black", 0x000000),
)

/**
 * The Paper (background), Ink (text) and Card fill of the Light and the Dark theme, each with the colour
 * picker, a reset, and a contrast line that warns under 4.5:1 and offers a Fix. Nothing is blocked.
 */
@Composable
fun PaperInkSection(
    appearance: AppearanceSettings,
    onPaperChange: (dark: Boolean, color: Int?) -> Unit,
    onInkChange: (dark: Boolean, color: Int?) -> Unit,
    onFixContrast: (dark: Boolean) -> Unit,
    onCardFillChange: (dark: Boolean, color: Int?) -> Unit,
    onFixCardContrast: (dark: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ThemeColours("Light Theme Colours", false, appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)
        ThemeColours("Dark Theme Colours", true, appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)
        SettingsNote(
            "Each theme keeps its own Paper, Ink and Card fill (the background of Sections, dialogs and menus). Outlines, dividers and secondary text follow them. " +
                "Reading widgets follow too. Reset returns to black and white.",
        )
    }
}

@Composable
private fun ThemeColours(
    title: String,
    dark: Boolean,
    appearance: AppearanceSettings,
    onPaperChange: (Boolean, Int?) -> Unit,
    onInkChange: (Boolean, Int?) -> Unit,
    onFixContrast: (Boolean) -> Unit,
    onCardFillChange: (Boolean, Int?) -> Unit,
    onFixCardContrast: (Boolean) -> Unit,
) {
    val defaultPaper = if (dark) 0x000000 else 0xFFFFFF
    val defaultInk = if (dark) 0xFFFFFF else 0x000000
    val paper = appearance.paper(dark)
    val ink = appearance.ink(dark)
    val shownPaper = paper ?: defaultPaper
    val shownInk = ink ?: defaultInk
    val contrast = PaperInk.contrast(shownPaper, shownInk)
    val cardFill = appearance.cardFill(dark)

    Column(Modifier.padding(bottom = KoSpacing.M)) {
        KoSection(title) {
            ColourChoiceRow(
                title = "Paper (background)",
                pickerTitle = "Choose Paper",
                colour = shownPaper,
                isDefault = paper == null,
                defaultName = if (dark) "Black" else "White",
                onChange = { onPaperChange(dark, it) },
                onReset = { onPaperChange(dark, null) },
            )
            KoDivider()
            ColourChoiceRow(
                title = "Ink (text)",
                pickerTitle = "Choose Ink",
                colour = shownInk,
                isDefault = ink == null,
                defaultName = if (dark) "White" else "Black",
                onChange = { onInkChange(dark, it) },
                onReset = { onInkChange(dark, null) },
            )
            KoDivider()
            val readable = PaperInk.isReadable(shownPaper, shownInk)
            KoRow(
                title = "Contrast ${"%.1f".format(contrast)}:1",
                supporting = if (readable) "Easy to read." else "Hard to read. Text needs at least 4.5:1.",
                trailing = if (readable) null else {
                    { KoButton(onClick = { onFixContrast(dark) }, label = "Fix") }
                },
            )
            KoDivider()
            ColourChoiceRow(
                title = "Card fill",
                pickerTitle = "Choose Card Fill",
                colour = cardFill ?: shownPaper,
                isDefault = cardFill == null,
                defaultName = "Same as Paper",
                onChange = { onCardFillChange(dark, it) },
                onReset = { onCardFillChange(dark, null) },
            )
            if (cardFill != null && !PaperInk.isReadable(cardFill, shownInk)) {
                KoDivider()
                KoRow(
                    title = "Text on cards ${"%.1f".format(PaperInk.contrast(cardFill, shownInk))}:1",
                    supporting = "Hard to read on cards. Text needs at least 4.5:1.",
                    trailing = { KoButton(onClick = { onFixCardContrast(dark) }, label = "Fix") },
                )
            }
        }
    }
}

@Composable
private fun ColourChoiceRow(
    title: String,
    pickerTitle: String,
    colour: Int,
    isDefault: Boolean,
    defaultName: String,
    onChange: (Int) -> Unit,
    onReset: () -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val colors = LocalKoColors.current
    KoRow(
        title = title,
        supporting = if (isDefault) defaultName else AccentResolver.formatHex(colour),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .padding(end = KoSpacing.S)
                        .size(32.dp)
                        .background(Color(AccentResolver.opaque(colour)), CircleShape)
                        .border(BorderStroke(1.dp, colors.gray500), CircleShape),
                ) {}
                KoButton(onClick = { picking = true }, label = "Choose")
                if (!isDefault) {
                    KoButton(onClick = onReset, label = "Reset", variant = KoButtonVariant.Text)
                }
            }
        },
    )
    if (picking) {
        KoColourPickerDialog(
            title = pickerTitle,
            initial = colour,
            swatches = PaperInkSwatches,
            onConfirm = {
                picking = false
                onChange(it)
            },
            onDismiss = { picking = false },
        )
    }
}
