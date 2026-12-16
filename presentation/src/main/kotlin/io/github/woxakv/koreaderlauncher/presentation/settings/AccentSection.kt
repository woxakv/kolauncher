package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoColourPickerDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwatch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoDarkTheme
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver

/** [AccentSection] wired to its ViewModel, for the Appearance page. */
@Composable
fun AccentSettingsRoute(modifier: Modifier = Modifier) {
    val viewModel: AccentSettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()
    val dark = LocalKoDarkTheme.current
    LaunchedEffect(dark) { viewModel.onDarkThemeChanged(dark) }
    AccentSection(
        state = state,
        onModeSelected = viewModel::onModeSelected,
        onColourChosen = viewModel::onColourChosen,
        modifier = modifier,
    )
}

/**
 * The Accent card: Off, System (with a swatch of the colour it would use now) and Custom (eight
 * swatches and a hex field). Colours shown are the contrast-adjusted ones the theme will draw.
 */
@Composable
fun AccentSection(
    state: AccentState,
    onModeSelected: (AccentMode) -> Unit,
    onColourChosen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        KoSection(stringResource(R.string.accent)) {
            state.modes.forEachIndexed { index, mode ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = when (mode) {
                        AccentMode.OFF -> stringResource(R.string.accent_off)
                        AccentMode.SYSTEM -> stringResource(R.string.accent_system)
                        AccentMode.CUSTOM -> stringResource(R.string.accent_custom)
                    },
                    selected = mode == state.mode,
                    onSelect = { onModeSelected(mode) },
                    supporting = when (mode) {
                        AccentMode.OFF -> stringResource(R.string.accent_off_note)
                        AccentMode.SYSTEM -> stringResource(R.string.accent_system_note)
                        AccentMode.CUSTOM -> null
                    },
                )
                if (mode == AccentMode.SYSTEM && state.systemPreview != null) {
                    KoDivider()
                    ColourRow(stringResource(R.string.accent_system_now), state.systemPreview)
                }
            }
            if (state.mode == AccentMode.CUSTOM) {
                KoDivider()
                CustomColourRow(state, onColourChosen)
            }
        }
        SettingsNote(stringResource(R.string.accent_note))
    }
}

@Composable
private fun ColourRow(title: String, shown: Int) {
    KoRow(
        title = title,
        supporting = AccentResolver.formatHex(shown),
        trailing = { AccentDot(shown, selected = false, modifier = Modifier.padding(end = KoSpacing.XS)) },
    )
}

/** The chosen Custom colour, with a button that opens the colour picker. */
@Composable
private fun CustomColourRow(state: AccentState, onColourChosen: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val chosen = state.customColour ?: state.swatches.first().color
    KoRow(
        title = stringResource(R.string.colour),
        supporting = AccentResolver.formatHex(chosen),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentDot(state.customPreview ?: chosen, selected = false, modifier = Modifier.padding(end = KoSpacing.S))
                KoButton(onClick = { picking = true }, label = stringResource(R.string.choose))
            }
        },
    )
    state.customPreview?.let {
        KoDivider()
        ColourRow(stringResource(R.string.colour_used), it)
    }
    if (picking) {
        KoColourPickerDialog(
            title = stringResource(R.string.choose_accent),
            initial = chosen,
            swatches = state.swatches.map { KoSwatch(swatchName(it.name), it.color) },
            onConfirm = {
                picking = false
                onColourChosen(it)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun swatchName(name: String): String = when (name) {
    "Blue" -> stringResource(R.string.swatch_blue)
    "Teal" -> stringResource(R.string.swatch_teal)
    "Green" -> stringResource(R.string.swatch_green)
    "Olive" -> stringResource(R.string.swatch_olive)
    "Orange" -> stringResource(R.string.swatch_orange)
    "Red" -> stringResource(R.string.swatch_red)
    "Magenta" -> stringResource(R.string.swatch_magenta)
    "Purple" -> stringResource(R.string.swatch_purple)
    else -> name
}

/**
 * A round swatch. The selected one has a 3dp ink outline and a check mark; the others a 1dp gray
 * outline, so the choice never rests on colour alone.
 */
@Composable
private fun AccentDot(shown: Int, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalKoColors.current
    val fill = Color(AccentResolver.opaque(shown))
    val mark = Color(AccentResolver.opaque(AccentResolver.onAccentFor(shown)))
    Box(
        modifier
            .size(40.dp)
            .background(fill, CircleShape)
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.ink else colors.gray500), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Text("✓", style = MaterialTheme.typography.styleFor(KoTextRole.Body), color = mark)
    }
}
