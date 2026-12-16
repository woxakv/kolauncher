package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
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
private val PaperInkSwatches: List<KoSwatch>
    @Composable get() = listOf(
    KoSwatch(stringResource(R.string.colour_white), 0xFFFFFF),
    KoSwatch(stringResource(R.string.colour_cream), 0xF4ECD8),
    KoSwatch(stringResource(R.string.colour_light_gray), 0xE6E6E6),
    KoSwatch(stringResource(R.string.colour_sage), 0xDCE5D5),
    KoSwatch(stringResource(R.string.colour_dark_gray), 0x333333),
    KoSwatch(stringResource(R.string.colour_charcoal), 0x1E1E1E),
    KoSwatch(stringResource(R.string.colour_navy), 0x0B1F3A),
    KoSwatch(stringResource(R.string.colour_black), 0x000000),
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
        ThemeColours(stringResource(R.string.light_colours), false, appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)
        ThemeColours(stringResource(R.string.dark_colours), true, appearance, onPaperChange, onInkChange, onFixContrast, onCardFillChange, onFixCardContrast)
        SettingsNote(stringResource(R.string.paper_ink_note))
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
                title = stringResource(R.string.paper),
                pickerTitle = stringResource(R.string.choose_paper),
                colour = shownPaper,
                isDefault = paper == null,
                defaultName = stringResource(if (dark) R.string.colour_black else R.string.colour_white),
                onChange = { onPaperChange(dark, it) },
                onReset = { onPaperChange(dark, null) },
            )
            KoDivider()
            ColourChoiceRow(
                title = stringResource(R.string.ink_text),
                pickerTitle = stringResource(R.string.choose_ink),
                colour = shownInk,
                isDefault = ink == null,
                defaultName = stringResource(if (dark) R.string.colour_white else R.string.colour_black),
                onChange = { onInkChange(dark, it) },
                onReset = { onInkChange(dark, null) },
            )
            KoDivider()
            val readable = PaperInk.isReadable(shownPaper, shownInk)
            KoRow(
                title = stringResource(R.string.contrast, "%.1f".format(contrast)),
                supporting = stringResource(if (readable) R.string.easy_to_read else R.string.hard_to_read),
                trailing = if (readable) null else {
                    { KoButton(onClick = { onFixContrast(dark) }, label = stringResource(R.string.fix)) }
                },
            )
            KoDivider()
            ColourChoiceRow(
                title = stringResource(R.string.card_fill),
                pickerTitle = stringResource(R.string.choose_card_fill),
                colour = cardFill ?: shownPaper,
                isDefault = cardFill == null,
                defaultName = stringResource(R.string.same_as_paper),
                onChange = { onCardFillChange(dark, it) },
                onReset = { onCardFillChange(dark, null) },
            )
            if (cardFill != null && !PaperInk.isReadable(cardFill, shownInk)) {
                KoDivider()
                KoRow(
                    title = stringResource(R.string.cards_contrast, "%.1f".format(PaperInk.contrast(cardFill, shownInk))),
                    supporting = stringResource(R.string.cards_hard_to_read),
                    trailing = { KoButton(onClick = { onFixCardContrast(dark) }, label = stringResource(R.string.fix)) },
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
                KoButton(onClick = { picking = true }, label = stringResource(R.string.choose))
                if (!isDefault) {
                    KoButton(onClick = onReset, label = stringResource(R.string.reset), variant = KoButtonVariant.Text)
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
