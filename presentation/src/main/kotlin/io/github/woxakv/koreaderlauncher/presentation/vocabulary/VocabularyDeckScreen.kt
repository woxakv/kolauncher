package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyScroll
import androidx.compose.foundation.border
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFilterChipRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoIconButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMultiSelectFilterChipRow
import io.github.woxakv.koreaderlauncher.designsystem.components.koOutline
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.model.VocabDeck
import io.github.woxakv.koreaderlauncher.domain.model.VocabDictionary
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterOptions
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.model.VocabWordListItem
import io.github.woxakv.koreaderlauncher.domain.model.VocabWordSortOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyDeckScreen(
    deck: VocabDeck?,
    filterOptions: VocabFilterOptions,
    filterSelection: VocabFilterSelection,
    wordList: List<VocabWordListItem>,
    sortOrder: VocabWordSortOrder,
    sortReversed: Boolean,
    onBookFilterToggled: (Long) -> Unit,
    onLanguageFilterToggled: (String) -> Unit,
    onSelectAllBooks: () -> Unit,
    onDeselectAllBooks: () -> Unit,
    onSelectAllLanguages: () -> Unit,
    onDeselectAllLanguages: () -> Unit,
    onSortOrderChanged: (VocabWordSortOrder) -> Unit,
    onSortReversed: () -> Unit,
    onWordSelected: (Int) -> Unit,
    onStudy: () -> Unit,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    dictionaries: List<VocabDictionary> = emptyList(),
    skippedDictionaries: List<SkippedDictionary> = emptyList(),
    onDictionariesOpened: () -> Unit = {},
    onDictionaryToggled: (String) -> Unit = {},
) {
    // The chip rows live in a sheet that is closed by default: with a real
    // library (16+ books) they used to push the Study button off-screen.
    var showFilters by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    var showDictionaries by remember { mutableStateOf(false) }
    val dictionarySheetState = rememberModalBottomSheetState()

    // A LazyColumn, not a scrolling Column: the word list below the header
    // is one row per logged word (100+ on a real library), and a plain
    // Column would compose every one of them eagerly.
    val listState = rememberLazyListState()
    VolumeKeyScroll(listState)
    LazyColumn(state = listState, modifier = modifier.fillMaxSize().padding(KoSpacing.M)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.vocabulary_title),
                    style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle),
                    modifier = Modifier.weight(1f),
                )
                KoButton(onClick = onRefresh, label = stringResource(R.string.refresh), variant = KoButtonVariant.Text)
            }
            Spacer(Modifier.height(KoSpacing.M))

            if (isLoading) {
                Text(
                    text = stringResource(R.string.loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKoColors.current.gray700,
                )
                Spacer(Modifier.height(KoSpacing.S))
            }

            Text(
                text = stringResource(R.string.due_and_new, deck?.dueCount ?: 0, deck?.newCount ?: 0),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(KoSpacing.M))

            // Since the default state is now every book/language selected (not
            // empty - see VocabFilterSelection's doc), a raw selection-size count
            // would always show a badge, even when nothing is actually filtered
            // out. Only count an axis as "filtering" when it's a strict subset
            // of what's available.
            val isBooksFiltered = filterSelection.selectedBookIds.size < filterOptions.books.size
            val isLanguagesFiltered = filterSelection.selectedLanguages.size < filterOptions.languages.size
            val activeFilterCount = (if (isBooksFiltered) 1 else 0) + (if (isLanguagesFiltered) 1 else 0)
            KoButton(
                onClick = { showFilters = true },
                label = if (activeFilterCount > 0) {
                    stringResource(R.string.filters_counted, activeFilterCount)
                } else {
                    stringResource(R.string.filters)
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(KoSpacing.S))
            KoButton(
                onClick = {
                    onDictionariesOpened()
                    showDictionaries = true
                },
                label = stringResource(R.string.dictionaries),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(KoSpacing.L))

            val queueSize = deck?.queue?.size ?: 0
            if (queueSize > 0) {
                KoButton(
                    onClick = onStudy,
                    label = stringResource(R.string.study),
                    modifier = Modifier.fillMaxWidth(),
                    variant = KoButtonVariant.Primary,
                )
            } else {
                // Two distinct nothing-to-do states: no vocabulary at all (also
                // what a failed read degrades to, per this screen's Stats-style
                // error convention) versus everything already scheduled ahead.
                Text(
                    text = if (filterOptions.books.isEmpty()) {
                        stringResource(R.string.no_vocabulary)
                    } else {
                        stringResource(R.string.no_cards_due)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKoColors.current.gray700,
                )
            }
        }

        // The browsable list, which is deliberately not the study queue: every
        // word the filter lets through, whether or not it's due.
        if (wordList.isNotEmpty()) {
            item {
                Spacer(Modifier.height(KoSpacing.L))
                SortRow(
                    sortOrder = sortOrder,
                    sortReversed = sortReversed,
                    onSortOrderChanged = onSortOrderChanged,
                    onSortReversed = onSortReversed,
                )
                Spacer(Modifier.height(KoSpacing.S))
            }

            itemsIndexed(wordList) { index, item ->
                WordRow(item = item, onClick = { onWordSelected(index) })
            }
        }
    }

    if (showDictionaries) {
        ModalBottomSheet(
            onDismissRequest = { showDictionaries = false },
            sheetState = dictionarySheetState,
            modifier = koOutline()?.let { Modifier.border(it, BottomSheetDefaults.ExpandedShape) } ?: Modifier,
        ) {
            Column(
                modifier = Modifier
                    .padding(KoSpacing.M)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(R.string.dictionaries), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
                Spacer(Modifier.height(KoSpacing.S))
                if (dictionaries.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_dictionary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKoColors.current.gray700,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.dictionaries_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKoColors.current.gray700,
                    )
                    Spacer(Modifier.height(KoSpacing.S))
                    KoMultiSelectFilterChipRow(
                        options = dictionaries.map { it.folderName to "${it.name} (${it.language})" },
                        selected = dictionaries.filter { it.enabled }.map { it.folderName }.toSet(),
                        onToggle = onDictionaryToggled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                skippedDictionariesNote(LocalContext.current.resources, skippedDictionaries)?.let { note ->
                    Spacer(Modifier.height(KoSpacing.L))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalKoColors.current.gray700,
                    )
                }
                Spacer(Modifier.height(KoSpacing.L))
            }
        }
    }

    if (showFilters) {
        ModalBottomSheet(
            onDismissRequest = { showFilters = false },
            sheetState = sheetState,
            modifier = koOutline()?.let { Modifier.border(it, BottomSheetDefaults.ExpandedShape) } ?: Modifier,
        ) {
            Column(
                modifier = Modifier
                    .padding(KoSpacing.M)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (filterOptions.books.isNotEmpty()) {
                    Text(stringResource(R.string.books), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
                    Spacer(Modifier.height(KoSpacing.S))
                    SelectAllRow(
                        onSelectAll = onSelectAllBooks,
                        onDeselectAll = onDeselectAllBooks,
                    )
                    Spacer(Modifier.height(KoSpacing.S))
                    KoMultiSelectFilterChipRow(
                        // The chip's identity is the stable numeric title id; the
                        // book's name is only ever its label.
                        options = filterOptions.books.map { it.titleId to it.name },
                        selected = filterSelection.selectedBookIds,
                        onToggle = onBookFilterToggled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(KoSpacing.L))
                }

                if (filterOptions.languages.isNotEmpty()) {
                    if (filterOptions.books.isNotEmpty()) {
                        KoDivider()
                        Spacer(Modifier.height(KoSpacing.L))
                    }
                    Text(stringResource(R.string.languages), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader))
                    Spacer(Modifier.height(KoSpacing.S))
                    SelectAllRow(
                        onSelectAll = onSelectAllLanguages,
                        onDeselectAll = onDeselectAllLanguages,
                    )
                    Spacer(Modifier.height(KoSpacing.S))
                    KoMultiSelectFilterChipRow(
                        options = filterOptions.languages.map { it to it },
                        selected = filterSelection.selectedLanguages,
                        onToggle = onLanguageFilterToggled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(KoSpacing.L))
                }
            }
        }
    }
}

/**
 * A single-choice picker (exactly one order at a time, so the single-select
 * [KoFilterChipRow], not the multi-select one used for books/languages) plus a
 * reverse toggle - the toggle flips whichever order is chosen rather than
 * doubling the number of chips.
 */
@Composable
private fun SortRow(
    sortOrder: VocabWordSortOrder,
    sortReversed: Boolean,
    onSortOrderChanged: (VocabWordSortOrder) -> Unit,
    onSortReversed: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KoFilterChipRow(
            options = listOf(
                VocabWordSortOrder.ALPHABETICAL to "A–Z",
                VocabWordSortOrder.LAST_ADDED to stringResource(R.string.sort_recent),
                VocabWordSortOrder.LAST_STUDIED to stringResource(R.string.sort_studied),
            ),
            selected = sortOrder,
            onSelected = onSortOrderChanged,
            modifier = Modifier.weight(1f),
        )
        KoIconButton(onClick = onSortReversed) { tint ->
            Icon(
                imageVector = Icons.Default.SwapVert,
                contentDescription = stringResource(if (sortReversed) R.string.sort_ascending else R.string.sort_descending),
                tint = tint,
            )
        }
    }
}

/**
 * One browsable word. The book is a subtitle rather than a second column:
 * titles are long and the Palma's screen is narrow, so a two-column row
 * would truncate both halves.
 */
@Composable
private fun WordRow(item: VocabWordListItem, onClick: () -> Unit) {
    val gray700 = LocalKoColors.current.gray700
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = KoSpacing.S),
    ) {
        Text(
            // Same "[en] " convention as the study/detail screens, but shown
            // in a lighter color than the word itself here - this is a dense
            // list, and a full-weight bracketed prefix on every row would
            // compete with the word for attention more than it should.
            text = buildAnnotatedString {
                item.definition?.language?.let { language ->
                    withStyle(SpanStyle(color = gray700)) {
                        append("[$language] ")
                    }
                }
                append(item.word.word)
            },
            // The word is in the Quote role's font, at the row's usual size.
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MaterialTheme.typography.styleFor(KoTextRole.Quote).fontFamily,
            ),
        )
        item.word.bookTitle?.let { bookTitle ->
            Text(
                text = bookTitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalKoColors.current.gray700,
            )
        }
    }
}

/**
 * Two distinct bulk actions: "Select All" writes the full current set of
 * available options (every chip highlights), "Deselect All" writes an empty
 * set (every chip un-highlights, and - correctly - zero cards show). See
 * VocabFilterSelection's doc: there's no more "empty means show everything"
 * special case, so these two are genuinely different states now, not two
 * labels for the same one.
 */
@Composable
private fun SelectAllRow(
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        KoButton(onClick = onSelectAll, label = stringResource(R.string.select_all))
        Spacer(Modifier.width(KoSpacing.S))
        KoButton(onClick = onDeselectAll, label = stringResource(R.string.deselect_all))
    }
}
