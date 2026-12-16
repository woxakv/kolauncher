package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoIconButton
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.model.VocabWordListItem

/**
 * One browsed word, opened from the list rather than from the study queue -
 * so the definition is shown straight away, with no "Show Answer" gate and no
 * grading: this is reference reading, not review.
 *
 * Previous/Next step through the currently filtered and sorted list. Both
 * buttons stay in place and are disabled at the ends of the list instead of
 * disappearing, so the row doesn't shift under a finger already reaching for
 * it.
 */
@Composable
fun VocabularyWordDetailScreen(
    item: VocabWordListItem,
    hasPrevious: Boolean,
    hasNext: Boolean,
    dictionaryOptions: List<VocabDefinition>,
    dictionaryNote: List<SkippedDictionary> = emptyList(),
    dictionaryIndex: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPreviousDictionary: () -> Unit,
    onNextDictionary: () -> Unit,
    onWordShown: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(KoSpacing.M).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // What actually triggers the dictionary load: the word opened from
        // the list, and every word reached with Previous/Next.
        LaunchedEffect(item.word.word) { onWordShown(item.word.word) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KoIconButton(onClick = onClose) { tint ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_word_list),
                    tint = tint,
                )
            }
            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(KoSpacing.L))
        // Same convention as the review card's faces: the language is a
        // property of the word (inferred from whichever dictionary answered)
        // and is omitted entirely when nothing was found, rather than shown
        // as a placeholder.
        Text(
            text = item.definition?.language?.let { "[$it] ${item.word.word}" } ?: item.word.word,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        item.word.bookTitle?.let { bookTitle ->
            Spacer(Modifier.height(KoSpacing.S))
            Text(
                text = bookTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKoColors.current.gray700,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(KoSpacing.L))
        DictionaryCycler(
            options = dictionaryOptions,
            index = dictionaryIndex,
            onPrevious = onPreviousDictionary,
            onNext = onNextDictionary,
        )
        Spacer(Modifier.height(KoSpacing.S))
        // Read from the cycling state, not from the item's own single
        // definition: this is what makes paging through dictionaries show a
        // different entry rather than just move a counter. Falls back to the
        // "not found" wording both before the lookup lands and when it finds
        // nothing.
        TruncatableText(
            text = dictionaryOptions.getOrNull(dictionaryIndex)?.text ?: noDefinitionText(LocalContext.current.resources, dictionaryNote),
            resetKey = item,
            style = MaterialTheme.typography.bodyLarge,
        )

        // KOReader's prev_context/next_context are exactly the text before
        // and after the word, never including the word itself, so it has to
        // be spliced back in. Neither half is trimmed before concatenation:
        // their own leading/trailing whitespace is what puts the right
        // spacing around the word - only the combined string's outer edges
        // are trimmed. Mirrors VocabularyReviewScreen exactly.
        val context = buildString {
            item.word.prevContext?.let { append(it) }
            append(item.word.word)
            item.word.nextContext?.let { append(it) }
        }.trim()
        if (context.isNotEmpty()) {
            Spacer(Modifier.height(KoSpacing.L))
            Text(
                text = context,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKoColors.current.gray700,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(KoSpacing.XL))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
        ) {
            KoButton(onClick = onPrevious, label = stringResource(R.string.previous), enabled = hasPrevious, modifier = Modifier.weight(1f))
            KoButton(
                onClick = onNext,
                label = stringResource(R.string.next),
                enabled = hasNext,
                modifier = Modifier.weight(1f),
                variant = KoButtonVariant.Primary,
            )
        }
    }
}
