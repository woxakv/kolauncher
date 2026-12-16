package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalCustomFonts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.presentation.settings.FontPickerDialog
import io.github.woxakv.koreaderlauncher.presentation.settings.StepperRow
import io.github.woxakv.koreaderlauncher.presentation.settings.choices
import io.github.woxakv.koreaderlauncher.presentation.settings.label

/** The Advanced Appearance section of the widget being configured, drawn under its own settings. */
val LocalAdvancedAppearance = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

private val followGlobal: String
    @Composable get() = stringResource(R.string.follow_global)

/**
 * One widget's fonts and text sizes, closed until asked for. It lists only the Type roles [kind]
 * shows; whatever is left unset follows the global look.
 */
@Composable
fun AdvancedAppearanceSection(
    kind: ReadingWidgetKind,
    overrides: WidgetTextOverrides,
    fonts: FontSettings,
    onChange: (WidgetTextOverrides) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf<TextRole?>(null) }

    AdvancedAppearanceCard {
        kind.sizes.forEach { (role, builtIn) ->
            val size = overrides.sizes[role]
            KoDivider()
            KoRow(
                title = stringResource(R.string.role_font, role.label),
                supporting = overrides.fonts[role]?.let { fonts.label(it, stringResource(R.string.system_font)) } ?: followGlobal,
                onClick = { picking = role },
            )
            KoDivider()
            StepperRow(
                title = stringResource(R.string.role_size, role.label),
                value = "${size ?: builtIn} sp",
                description = if (size == null) stringResource(R.string.usual_size) else null,
                canDecrease = (size ?: builtIn) > WidgetTextOverrides.MIN_SP,
                canIncrease = (size ?: builtIn) < WidgetTextOverrides.MAX_SP,
                onStep = { onChange(overrides.stepped(kind, role, it)) },
            )
        }
        if (overrides != WidgetTextOverrides()) {
            KoDivider()
            KoRow(title = stringResource(R.string.follow_global_again), onClick = { onChange(WidgetTextOverrides()) })
        }
    }

    picking?.let { role ->
        FontPickerDialog(
            title = stringResource(R.string.role_font, role.label),
            fonts = fonts,
            options = listOf(null) + fonts.choices(),
            selected = overrides.fonts[role],
            unset = followGlobal,
            onSelect = {
                onChange(overrides.withFont(role, it))
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

/** The closed Advanced Appearance section; [rows] shows once it is opened. */
@Composable
internal fun AdvancedAppearanceCard(scope: String = stringResource(R.string.for_this_widget), rows: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }

    KoSection(stringResource(R.string.advanced_appearance)) {
        KoRow(
            title = stringResource(R.string.fonts_and_size),
            supporting = scope,
            onClick = { open = !open },
            trailing = { Text(if (open) "▾" else "▸", style = MaterialTheme.typography.styleFor(KoTextRole.Body)) },
        )
        if (open) rows()
    }
}

/** One font choice of a Launcher widget; null follows the global look, as does a deleted font. */
@Composable
internal fun WidgetFontRow(title: String, font: FontRef?, onSelect: (FontRef?) -> Unit) {
    val fonts = LocalCustomFonts.current.settings
    val selected = font?.takeIf { it in fonts.choices() }
    var picking by rememberSaveable { mutableStateOf(false) }

    KoRow(title = title, supporting = selected?.let { fonts.label(it, stringResource(R.string.system_font)) } ?: followGlobal, onClick = { picking = true })
    if (picking) {
        FontPickerDialog(
            title = title,
            fonts = fonts,
            options = listOf(null) + fonts.choices(),
            selected = selected,
            unset = followGlobal,
            onSelect = {
                onSelect(it)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}
