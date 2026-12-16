package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoIconButton
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition

private const val COLLAPSED_MAX_LINES = 4

/**
 * Left-aligned body text clamped to [COLLAPSED_MAX_LINES] lines with a
 * "Read more"/"Show less" toggle, shown only when the text actually overflows
 * that clamp. Dictionary definitions (now that
 * [StarDictDefinitionDataSource][io.github.woxakv.koreaderlauncher.data.local.dict.StarDictDefinitionDataSource]
 * preserves paragraph/list breaks) can run long enough to push the rest of a
 * screen out of reach, so both the review card's definition face and the word
 * detail screen clamp them this way.
 *
 * [resetKey] is a plain remember key, never read for its value: keying on it
 * (the card, the list item) resets both the expanded state and the overflow
 * flag when a new one loads, without needing ViewModel state for a purely
 * local UI concern.
 */
@Composable
internal fun TruncatableText(
    text: String,
    resetKey: Any?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    var expanded by remember(resetKey) { mutableStateOf(false) }
    var hasOverflow by remember(resetKey) { mutableStateOf(false) }

    Text(
        text = text,
        style = style,
        textAlign = TextAlign.Start,
        maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result -> hasOverflow = result.hasVisualOverflow },
        modifier = modifier.fillMaxWidth(),
    )
    // Once expanded, the now-fully-laid-out Text stops overflowing and
    // `hasOverflow` flips back to false on the next layout pass - the
    // `expanded` half of this check keeps the toggle visible so it can
    // still collapse back.
    if (hasOverflow || expanded) {
        KoButton(
            onClick = { expanded = !expanded },
            label = stringResource(if (expanded) R.string.show_less else R.string.read_more),
            variant = KoButtonVariant.Text,
        )
    }
}

/**
 * The name of the dictionary whose entry is currently on screen, with arrows
 * to page through the others - mirroring KOReader's own "◁◁ 2/3 ▷▷"
 * dictionary popup. Shared by the review card and the word detail screen,
 * which both show exactly one word at a time.
 *
 * Three states, by how much there is to cycle through:
 * - nothing found anywhere: renders nothing at all, rather than an empty row;
 * - exactly one dictionary: the plain centered label this used to be, with no
 *   arrows - there is nowhere to page to;
 * - more than one: arrows either side of "`Name (2/3)`".
 */
@Composable
internal fun DictionaryCycler(
    options: List<VocabDefinition>,
    index: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // getOrNull, not [index]: a lookup landing for a newly shown word swaps
    // the list out from under an index that was valid a frame ago.
    val current = options.getOrNull(index) ?: return

    if (options.size == 1) {
        Text(
            text = current.dictionaryName.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = LocalKoColors.current.gray700,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KoIconButton(onClick = onPrevious) { tint ->
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_dictionary),
                tint = tint,
            )
        }
        Text(
            text = "${current.dictionaryName.orEmpty()} (${index + 1}/${options.size})",
            style = MaterialTheme.typography.bodySmall,
            color = LocalKoColors.current.gray700,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        KoIconButton(onClick = onNext) { tint ->
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_dictionary),
                tint = tint,
            )
        }
    }
}
