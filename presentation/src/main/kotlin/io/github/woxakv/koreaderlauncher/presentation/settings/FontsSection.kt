package io.github.woxakv.koreaderlauncher.presentation.settings

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.label
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.presentation.page.OptionsRadioGroup

private const val MAX_NAME_LENGTH = 32

/** Which font a picker dialog is choosing: the Default, or one role's. */
private sealed interface Picking {
    data object Default : Picking
    data class Role(val role: TextRole) : Picking
}

/** Added fonts, the Default font and the font of each Type role. */
@Composable
internal fun FontsSection() {
    val viewModel: AppearanceSettingsViewModel = hiltViewModel()
    val appearance by viewModel.appearance.collectAsState()
    val fonts = appearance.fonts
    val missing by viewModel.missingFonts.collectAsState()
    val rejected by viewModel.fontRejected.collectAsState()
    val toName by viewModel.fontToName.collectAsState()
    val deleting by viewModel.deleteRequest.collectAsState()
    var picking by remember { mutableStateOf<Picking?>(null) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var attaching by rememberSaveable { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = attaching
        attaching = null
        if (uri != null) {
            if (target == null) viewModel.onFontPicked(uri.toString()) else viewModel.onFontFilePicked(target, uri.toString())
        }
    }

    val systemFont = stringResource(R.string.system_font)

    KoSection(stringResource(R.string.fonts)) {
        fonts.fonts.forEach { font ->
            KoRow(
                title = font.name,
                supporting = if (font.id in missing) stringResource(R.string.font_no_file) else null,
                trailing = {
                    Row {
                        if (font.id in missing) {
                            KoButton(onClick = { attaching = font.id; picker.launch(FONT_MIME_TYPES) }, label = stringResource(R.string.add_file))
                            Spacer(Modifier.width(KoSpacing.S))
                        }
                        KoButton(onClick = { renaming = font.id }, label = stringResource(R.string.rename), variant = KoButtonVariant.Text)
                        KoButton(onClick = { viewModel.onAskDeleteFont(font.id) }, label = stringResource(R.string.delete), variant = KoButtonVariant.Text)
                    }
                },
            )
            KoDivider()
        }
        KoRow(
            title = stringResource(R.string.add_font),
            supporting = stringResource(R.string.font_file_types),
            trailing = { KoButton(onClick = { attaching = null; picker.launch(FONT_MIME_TYPES) }, label = stringResource(R.string.choose)) },
        )
        if (rejected) {
            KoDivider()
            KoRow(title = stringResource(R.string.not_a_font))
        }
        KoDivider()
        KoRow(title = stringResource(R.string.default_font), supporting = fonts.label(fonts.default, systemFont), onClick = { picking = Picking.Default })
        TextRole.entries.forEach { role ->
            KoDivider()
            KoRow(
                title = role.label,
                supporting = fonts.roles[role]?.let { fonts.label(it, systemFont) } ?: stringResource(R.string.font_default),
                onClick = { picking = Picking.Role(role) },
            )
        }
    }
    SettingsNote(stringResource(R.string.fonts_note))

    picking?.let { target ->
        FontPickerDialog(
            title = when (target) {
                Picking.Default -> stringResource(R.string.default_font)
                is Picking.Role -> stringResource(R.string.role_font, target.role.label)
            },
            fonts = fonts,
            // A role can also follow the Default, shown as no font of its own.
            options = if (target is Picking.Role) listOf(null) + fonts.choices() else fonts.choices(),
            selected = if (target is Picking.Role) fonts.roles[target.role] else fonts.default,
            unset = stringResource(R.string.font_default),
            onSelect = { font ->
                when (target) {
                    Picking.Default -> font?.let(viewModel::onDefaultFontSelected)
                    is Picking.Role -> viewModel.onRoleFontSelected(target.role, font)
                }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }

    // A font just added is offered for naming at once.
    (renaming ?: toName)?.let { id ->
        val font = fonts.fonts.firstOrNull { it.id == id } ?: return@let
        RenameFontDialog(
            name = font.name,
            onSave = { viewModel.onRenameFont(id, it); renaming = null },
            onDismiss = { viewModel.onFontNamed(); renaming = null },
        )
    }

    deleting?.let { request ->
        KoDialog(
            onDismissRequest = viewModel::onCancelDeleteFont,
            title = { Text(stringResource(R.string.delete_named, request.name)) },
            text = {
                Text(
                    if (request.places.isEmpty()) {
                        stringResource(R.string.font_file_removed)
                    } else {
                        stringResource(R.string.font_used_by, request.places.joinToString())
                    },
                )
            },
            confirmButton = { KoButton(onClick = viewModel::onConfirmDeleteFont, label = stringResource(R.string.delete), variant = KoButtonVariant.Primary) },
            dismissButton = { KoButton(onClick = viewModel::onCancelDeleteFont, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
        )
    }
}

/** Picks one of [options]; a null option is [unset]. */
@Composable
internal fun FontPickerDialog(
    title: String,
    fonts: FontSettings,
    options: List<FontRef?>,
    selected: FontRef?,
    unset: String,
    onSelect: (FontRef?) -> Unit,
    onDismiss: () -> Unit,
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OptionsRadioGroup(
                title = stringResource(R.string.font),
                options = options,
                selected = selected,
                label = { font -> font?.let { fonts.label(it, stringResource(R.string.system_font)) } ?: unset },
                onSelect = onSelect,
            )
        },
        confirmButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}

@Composable
private fun RenameFontDialog(name: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var edited by rememberSaveable(name) { mutableStateOf(name) }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.name_this_font)) },
        text = { KoTextField(value = edited, onValueChange = { edited = it.take(MAX_NAME_LENGTH) }, placeholder = stringResource(R.string.look_name)) },
        confirmButton = {
            KoButton(onClick = { onSave(edited) }, label = stringResource(R.string.save), variant = KoButtonVariant.Primary, enabled = edited.isNotBlank())
        },
        dismissButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.cancel), variant = KoButtonVariant.Text) },
    )
}
