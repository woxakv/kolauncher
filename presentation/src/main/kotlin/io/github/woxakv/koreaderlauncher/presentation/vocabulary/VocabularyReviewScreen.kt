package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.ui.text.font.FontWeight
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoIconButton
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.domain.model.VocabCard
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardDirection
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.model.VocabGrade

/**
 * One flashcard, front-only until revealed. A null [card] means the queue
 * has been worked through (or was empty to begin with) - the same "nothing
 * more to review" state either way, so no separate session-complete screen.
 *
 * Nothing here uses color to signal anything: the four grade buttons are
 * told apart by their labels alone, per the theme's black and white rule.
 */
@Composable
fun VocabularyReviewScreen(
    card: VocabCard?,
    showAnswer: Boolean,
    dictionaryOptions: List<VocabDefinition>,
    dictionaryNote: List<SkippedDictionary> = emptyList(),
    dictionaryIndex: Int,
    onReveal: () -> Unit,
    onGrade: (VocabGrade) -> Unit,
    onPreviousDictionary: () -> Unit,
    onNextDictionary: () -> Unit,
    onWordShown: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val revealRequester = remember { BringIntoViewRequester() }

    Column(
        modifier = modifier.fillMaxSize().padding(KoSpacing.M).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LaunchedEffect(showAnswer) {
            if (showAnswer) revealRequester.bringIntoView()
        }

        // What actually triggers the dictionary load: the very first card,
        // and every card reached by grading the one before it.
        LaunchedEffect(card?.word?.word) { card?.word?.word?.let(onWordShown) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KoIconButton(onClick = onBack) { tint ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_deck),
                    tint = tint,
                )
            }
            Spacer(Modifier.weight(1f))
        }

        if (card == null) {
            Text(
                text = stringResource(R.string.no_cards_due),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKoColors.current.gray700,
            )
            return@Column
        }

        val wordSide = card.word.word
        // Read from the cycling state, not from the card's own single
        // definition: this is what makes paging through dictionaries show a
        // different entry rather than just move a counter. Falls back to the
        // "not found" wording both before the lookup lands and when it finds
        // nothing.
        val definitionSide = dictionaryOptions.getOrNull(dictionaryIndex)?.text ?: noDefinitionText(LocalContext.current.resources, dictionaryNote)
        val isWordFirst = card.direction == VocabCardDirection.WORD_TO_DEFINITION

        Spacer(Modifier.height(KoSpacing.L))
        CardFace(text = if (isWordFirst) wordSide else definitionSide, isWord = isWordFirst, card = card)

        if (!showAnswer) {
            Spacer(Modifier.height(KoSpacing.XL))
            KoButton(
                onClick = onReveal,
                label = stringResource(R.string.show_answer),
                modifier = Modifier.fillMaxWidth(),
                variant = KoButtonVariant.Primary,
            )
            return@Column
        }

        Spacer(Modifier.height(KoSpacing.L))
        KoDivider(modifier = Modifier.bringIntoViewRequester(revealRequester))
        Spacer(Modifier.height(KoSpacing.L))

        DictionaryCycler(
            options = dictionaryOptions,
            index = dictionaryIndex,
            onPrevious = onPreviousDictionary,
            onNext = onNextDictionary,
        )
        Spacer(Modifier.height(KoSpacing.S))
        CardFace(text = if (isWordFirst) definitionSide else wordSide, isWord = !isWordFirst, card = card)

        // The sentence the word was looked up in, shown on the answer side
        // regardless of direction - useful context either way. KOReader's
        // prev_context/next_context are exactly the text before and after
        // the word, never including the word itself, so it has to be
        // spliced back in here - joining the two halves alone (as this used
        // to do) silently drops the one word the excerpt is supposed to be
        // about. Neither half is trimmed before concatenation: their own
        // leading/trailing whitespace is what puts the right spacing around
        // the word - only the final combined string's outer edges are
        // trimmed.
        val context = buildString {
            card.word.prevContext?.let { append(it) }
            append(card.word.word)
            card.word.nextContext?.let { append(it) }
        }.trim()
        if (context.isNotEmpty()) {
            Spacer(Modifier.height(KoSpacing.L))
            card.word.bookTitle?.let { bookTitle ->
                Text(
                    text = bookTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKoColors.current.gray700,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(KoSpacing.S))
            }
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
            GradeButton(stringResource(R.string.grade_again), VocabGrade.AGAIN, onGrade, Modifier.weight(1f))
            GradeButton(stringResource(R.string.grade_hard), VocabGrade.HARD, onGrade, Modifier.weight(1f))
            GradeButton(stringResource(R.string.grade_good), VocabGrade.GOOD, onGrade, Modifier.weight(1f))
            GradeButton(stringResource(R.string.grade_easy), VocabGrade.EASY, onGrade, Modifier.weight(1f))
        }
    }
}

/**
 * The word side gets `headlineMedium` (one short token, meant to be read at
 * a glance across a room); the definition side gets `bodyLarge`, since a
 * StarDict entry can run to several lines and would wrap badly at headline
 * size on a Palma-width screen.
 *
 * The definition side is also the only one truncated - see [TruncatableText],
 * which owns that clamp-and-toggle behaviour and is shared with
 * [VocabularyWordDetailScreen]; [card] is passed to it purely as a remember
 * key, so a new card starts collapsed again.
 */
@Composable
private fun CardFace(text: String, isWord: Boolean, card: VocabCard, modifier: Modifier = Modifier) {
    // The language is a property of the word itself (inferred from whichever
    // installed dictionary answered), not of which side happens to be
    // showing - so it's shown as a "[en] " prefix on both the word and the
    // definition face, not just one. Omitted entirely (no "[?]" placeholder)
    // when no definition was found anywhere, matching this app's usual
    // graceful-degradation convention rather than inventing a value.
    val displayText = card.definition?.language?.let { "[$it] $text" } ?: text

    if (isWord) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.styleFor(KoTextRole.Quote).copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    TruncatableText(
        text = displayText,
        resetKey = card,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier,
    )
}

@Composable
private fun GradeButton(
    label: String,
    grade: VocabGrade,
    onGrade: (VocabGrade) -> Unit,
    modifier: Modifier = Modifier,
) {
    KoButton(
        onClick = { onGrade(grade) },
        label = label,
        modifier = modifier,
        // Four buttons share one row on a narrow e-ink screen, so the
        // horizontal padding is trimmed right back to keep "Again" from
        // wrapping. The one Primary of the screen is Show Answer.
        contentPadding = PaddingValues(horizontal = KoSpacing.XS),
    )
}
